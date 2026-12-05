package com.jslib.md.translate;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.jslib.md.CommandHandler;
import com.jslib.md.DocumentSources;
import com.jslib.md.ProjectProperties;

/**
 * Translate document sources from English to every language from <code>languages</code> project property, using an OpenAI compatible chat completions API; see {@link TranslatorSettings} for service settings.
 * Translated files are written beside sources, with language suffix, e.g. <code>document_ro.md</code>. If a source file
 * is given, only that file is translated, to the languages of its document directory.
 */
public class Translator implements CommandHandler {
	private static final Logger log = LoggerFactory.getLogger(Translator.class);

	/**
	 * Sampling temperature for every attempt to get a translation with the same Markdown structure as the source chunk.
	 * First attempt is close to deterministic, for a faithful translation; retries use higher temperature since, with
	 * the same temperature, model tends to repeat the same mistake.
	 */
	static final float[] ATTEMPT_TEMPERATURES = { 0.2F, 0.5F, 0.8F };
	/** Attempts to get a translation with the same Markdown structure as the source chunk. */
	static final int STRUCTURE_ATTEMPTS = ATTEMPT_TEMPERATURES.length;

	private static final Pattern LINE_SEPARATOR = Pattern.compile("\\R");

	/** Completion client, null until execute if not provided by constructor. */
	private CompletionClient client;
	private int parallel;
	/** Requested translation languages; all configured languages if empty. */
	private final List<String> requestedLanguages;
	/** Single source file to translate, null for all document sources. */
	private final File sourceFile;

	/** Translator to all configured languages, with completion client configured from {@link TranslatorSettings} on execute. */
	public Translator() {
		this(List.of());
	}

	/**
	 * Translator to requested languages, all configured languages if none is requested, with completion client
	 * configured from {@link TranslatorSettings} on execute.
	 */
	public Translator(List<String> requestedLanguages) {
		this(requestedLanguages, null);
	}

	/**
	 * Translator of a single source file, all document sources if null, to requested languages, all configured languages
	 * if none is requested. Source file must be in the document directory given to execute, or in a subdirectory, e.g.
	 * <code>source.dir</code>, since languages are configured by document directory project properties.
	 */
	public Translator(List<String> requestedLanguages, File sourceFile) {
		this.requestedLanguages = requestedLanguages;
		this.sourceFile = sourceFile;
	}

	Translator(CompletionClient client, int parallel) {
		this(client, parallel, List.of());
	}

	Translator(CompletionClient client, int parallel, List<String> requestedLanguages) {
		this(client, parallel, requestedLanguages, null);
	}

	Translator(CompletionClient client, int parallel, List<String> requestedLanguages, File sourceFile) {
		this.client = client;
		this.parallel = parallel;
		this.requestedLanguages = requestedLanguages;
		this.sourceFile = sourceFile;
	}

	/**
	 * Translate document sources from document directory. A source is translated only if its target file does not
	 * exist or source was modified after target was last written; up to date targets are left untouched. A target file
	 * is written only if all its chunks are translated; translation continues with next file on failure and execution
	 * fails at the end if any file was not translated.
	 */
	@Override
	public void execute(File documentDir) throws Exception {
		if (client == null) {
			OpenAiClient openAiClient = new OpenAiClient();
			client = openAiClient;
			parallel = TranslatorSettings.parallel();
			log.debug("Translate using {} with {} parallel requests", openAiClient.uri(), parallel);
		}

		ProjectProperties projectProperties = ProjectProperties.load(documentDir);
		List<String> languages = languages(projectProperties);
		List<File> sources = sources(documentDir, projectProperties);

		int translated = 0;
		int upToDate = 0;
		int failed = 0;
		for (String language : languages) {
			for (File source : sources) {
				if (!source.isFile()) {
					log.warn("Skip missing file {}", source);
					continue;
				}
				boolean markdown = source.getName().endsWith(".md");
				String format = markdown ? "markdown" : "Java properties";
				File target = DocumentSources.localize(source, language);
				try {
					String text = Files.readString(source.toPath(), UTF_8);
					if (!markdown) {
						// project properties are settings, read only from default language file
						text = ProjectProperties.strip(text);
						if (!hasProperties(text)) {
							log.debug("Skip {}, without document properties to translate.", source);
							// translation left from a source that had document properties would be stale
							CommandHandler.delete(target);
							continue;
						}
					}
					if (isUpToDate(source, target)) {
						log.debug("Skip {}, translation {} is up to date.", source, target);
						++upToDate;
						continue;
					}
					text = translate(text, format, language);
					Files.writeString(target.toPath(), text, UTF_8);
					log.info("Translate {} to {}", source, target);
					++translated;
				} catch (IOException e) {
					log.error("Fail to translate {}: {}", source, e.getMessage());
					++failed;
				}
			}
		}

		if (failed > 0) {
			throw new IOException(String.format("Fail to translate %d of %d files.", failed, failed + translated));
		}
		if (translated == 0 && upToDate == 0) {
			throw new FileNotFoundException("No source files to translate in " + documentDir);
		}
	}

	/**
	 * Delete translations of document sources, for the same languages {@link #execute(File)} translates to; default
	 * language sources are never deleted. Translations are generated, so they are not meant to be edited manually.
	 */
	@Override
	public void clean(File documentDir) throws Exception {
		ProjectProperties projectProperties = ProjectProperties.load(documentDir);
		List<String> languages = languages(projectProperties);
		List<File> sources = sources(documentDir, projectProperties);
		for (String language : languages) {
			for (File source : sources) {
				CommandHandler.delete(DocumentSources.localize(source, language));
			}
		}
	}

	/**
	 * Default language files to translate: the source file, if given, otherwise all document translation sources. A
	 * given source file must be a Markdown or properties file in default language, i.e. not a translation.
	 */
	private List<File> sources(File documentDir, ProjectProperties projectProperties) throws IOException {
		if (sourceFile == null) {
			return new DocumentSources(documentDir, projectProperties).translationSources();
		}
		String name = sourceFile.getName();
		if (!sourceFile.isFile()) {
			throw new FileNotFoundException("Source file not found " + sourceFile);
		}
		if (!name.endsWith(".md") && !name.endsWith(".properties")) {
			throw new IllegalArgumentException("Source file is not Markdown or properties " + sourceFile);
		}
		if (!DocumentSources.isLanguageFile(name, null, projectProperties.languages)) {
			throw new IllegalArgumentException("Source file is a translation, not an English source " + sourceFile);
		}
		return List.of(sourceFile);
	}

	/**
	 * True if target translation exists and source was not modified after target was last written. Target last
	 * modified time is used instead of creation time since an overwritten file keeps its creation time, e.g. on NTFS.
	 */
	static boolean isUpToDate(File source, File target) {
		return target.isFile() && source.lastModified() <= target.lastModified();
	}

	/** True if properties file text has at least one property, i.e. a line that is neither blank nor comment. */
	static boolean hasProperties(String text) {
		return text.lines().map(String::strip).anyMatch(line -> !line.isEmpty() && !line.startsWith("#") && !line.startsWith("!"));
	}

	private List<String> languages(ProjectProperties projectProperties) {
		List<String> languages = projectProperties.languages(requestedLanguages);
		if (languages.isEmpty()) {
			throw new IllegalArgumentException("No languages to translate to. Set languages property, e.g. languages=ro, in document.properties or in installation conf/defaults.properties.");
		}
		return languages;
	}

	/**
	 * Translate text split into chunks of paragraphs, up to configured number of chunks concurrently. Translated chunks
	 * are joined in source order with a blank line, or a single line break for chunks continuing a too long paragraph,
	 * using source text line separator, and the result ends with a line separator. On first chunk failure pending chunks
	 * are canceled and the failure is rethrown.
	 *
	 * @param text source text, in English,
	 * @param format source format, used by prompt, e.g. Markdown,
	 * @param language target language tag, e.g. ro.
	 */
	String translate(String text, String format, String language) throws IOException, InterruptedException {
		String lineSeparator = text.contains("\r\n") ? "\r\n" : "\n";
		String paragraphsSeparator = lineSeparator + lineSeparator;
		String languageName = languageName(language);

		List<Chunks.Chunk> chunks = Chunks.split(text, paragraphsSeparator, Chunks.CHUNK_LENGTH);
		ExecutorService executor = Executors.newFixedThreadPool(Math.max(1, Math.min(parallel, chunks.size())), daemonThreads());
		try {
			CompletionService<String> completion = new ExecutorCompletionService<>(executor);
			List<Future<String>> futures = new ArrayList<>();
			for (int i = 0; i < chunks.size(); ++i) {
				String chunk = chunks.get(i).text();
				int index = i + 1;
				futures.add(completion.submit(() -> translateChunk(String.valueOf(index), chunk, format, languageName, lineSeparator)));
			}

			// wait in completion order to fail fast on first failed chunk
			for (int i = 0; i < futures.size(); ++i) {
				try {
					completion.take().get();
				} catch (ExecutionException e) {
					throw rethrow(e.getCause());
				}
				log.debug("Translated {} of {} chunks", i + 1, futures.size());
			}

			StringBuilder translation = new StringBuilder();
			for (int i = 0; i < futures.size(); ++i) {
				if (i > 0) {
					translation.append(chunks.get(i).continuation() ? lineSeparator : paragraphsSeparator);
				}
				translation.append(futures.get(i).get());
			}
			return translation.append(lineSeparator).toString();
		} catch (ExecutionException e) {
			// not reachable since all futures are already completed successfully
			throw new IllegalStateException(e);
		} finally {
			// cancel pending chunks on failure
			executor.shutdownNow();
		}
	}

	/** English language name used by prompt, e.g. Romanian for ro; language tag itself if not known. */
	static String languageName(String language) {
		Locale locale = Locale.forLanguageTag(language);
		String name = locale.getDisplayLanguage(Locale.ENGLISH);
		// unknown languages display as their own code
		return name.isEmpty() || name.equalsIgnoreCase(locale.getLanguage()) ? language : name;
	}

	/**
	 * Translation prompt for chunk. Identifiers model altered or dropped on previous attempts, if any, are listed on the
	 * instruction line so that model keeps them; chunk always follows the first blank line.
	 */
	static String prompt(String format, String languageName, String chunk, Collection<String> keepIdentifiers) {
		if (keepIdentifiers.isEmpty()) {
			return String.format("Translate this English %s text to %s:\n\n%s", format, languageName, chunk);
		}
		return String.format("Translate this English %s text to %s. Keep these identifiers exactly as written: %s.\n\n%s", format, languageName,
				String.join(", ", keepIdentifiers), chunk);
	}

	/**
	 * Translate chunk; if response is truncated, split chunk in halves at paragraph, or else line, boundaries and
	 * translate them one after another, recursively, joined like {@link #translate(String, String, String)} joins
	 * chunks. Besides a too long chunk, a local model may degenerate on some chunk, repeating white spaces up to tokens
	 * limit whatever temperature, while translating its parts. Truncation is rethrown if chunk is a single line.
	 *
	 * @param index chunk index for logging, with sub-chunk index after a dot for split chunks, e.g. 2.1.
	 */
	private String translateChunk(String index, String chunk, String format, String languageName, String lineSeparator) throws IOException, InterruptedException {
		try {
			return translateWholeChunk(index, chunk, format, languageName, lineSeparator);
		} catch (TruncatedResponseException e) {
			String paragraphsSeparator = lineSeparator + lineSeparator;
			List<Chunks.Chunk> halves = Chunks.split(chunk, paragraphsSeparator, (chunk.length() + 1) / 2);
			if (halves.size() < 2) {
				throw e;
			}
			log.debug("Chunk {} translation is truncated; split in {} chunks.", index, halves.size());
			StringBuilder translation = new StringBuilder();
			for (int i = 0; i < halves.size(); ++i) {
				if (i > 0) {
					translation.append(halves.get(i).continuation() ? lineSeparator : paragraphsSeparator);
				}
				translation.append(translateChunk(index + "." + (i + 1), halves.get(i).text(), format, languageName, lineSeparator));
			}
			return translation.toString();
		}
	}

	/**
	 * Translate chunk, repair known model artifacts and use source line separator. Translation is retried if structure
	 * differs from source, with higher temperature and a hint for identifiers missing from any previous attempt, and, if
	 * still different after all attempts, the last translation is used with a warning.
	 */
	private String translateWholeChunk(String index, String chunk, String format, String languageName, String lineSeparator) throws IOException, InterruptedException {
		String translation = null;
		// accumulated over attempts since model may alter a different identifier on retry
		Set<String> missingIdentifiers = new LinkedHashSet<>();
		for (int attempt = 1; attempt <= STRUCTURE_ATTEMPTS; ++attempt) {
			translation = StructureCheck.repair(chunk, client.complete(prompt(format, languageName, chunk, missingIdentifiers), ATTEMPT_TEMPERATURES[attempt - 1]).strip());
			String difference = StructureCheck.difference(chunk, translation);
			if (difference == null) {
				break;
			}
			missingIdentifiers.addAll(StructureCheck.missingIdentifiers(chunk, translation));
			if (attempt < STRUCTURE_ATTEMPTS) {
				log.debug("Chunk {} translation differs from source: {}; retry {} of {}.", index, difference, attempt, STRUCTURE_ATTEMPTS - 1);
			} else {
				log.warn("Chunk {} translation differs from source: {}. Please review translation starting with: {}", index, difference, firstLine(translation));
			}
		}
		return LINE_SEPARATOR.matcher(translation).replaceAll(lineSeparator);
	}

	private static String firstLine(String text) {
		String line = text.lines().findFirst().orElse("");
		return line.length() > 80 ? line.substring(0, 80) + "..." : line;
	}

	private static IOException rethrow(Throwable cause) throws InterruptedException {
		if (cause instanceof IOException) {
			return (IOException) cause;
		}
		if (cause instanceof InterruptedException) {
			throw (InterruptedException) cause;
		}
		if (cause instanceof RuntimeException) {
			throw (RuntimeException) cause;
		}
		if (cause instanceof Error) {
			throw (Error) cause;
		}
		return new IOException(cause);
	}

	/** Daemon threads do not keep JVM alive if a canceled request ignores interruption. */
	private static ThreadFactory daemonThreads() {
		AtomicInteger index = new AtomicInteger();
		return runnable -> {
			Thread thread = new Thread(runnable, "translate-" + index.incrementAndGet());
			thread.setDaemon(true);
			return thread;
		};
	}
}
