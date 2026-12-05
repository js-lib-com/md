package com.jslib.md.translate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.not;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.junit.Test;

public class TranslatorTest {
	@Test
	public void GivenRequestedLanguage_WhenExecute_ThenTranslateOnlyToRequestedLanguage() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.writeString(documentDir.resolve("document.properties"), "languages=ro, de\n");
		Files.writeString(documentDir.resolve("document.md"), "# Intro\n");
		List<String> prompts = Collections.synchronizedList(new ArrayList<>());
		Translator translator = new Translator((prompt, temperature) -> {
			prompts.add(prompt);
			return prompt.substring(prompt.indexOf("\n\n") + 2);
		}, 1, List.of("de"));

		// WHEN
		translator.execute(documentDir.toFile());

		// THEN
		assertThat(prompts, hasSize(1));
		assertThat(prompts.get(0), containsString("markdown text to German"));
		assertThat(Files.isRegularFile(documentDir.resolve("document_de.md")), equalTo(true));
		assertThat(Files.exists(documentDir.resolve("document_ro.md")), equalTo(false));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenSourceFile_WhenExecute_ThenTranslateOnlyThatFile() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.createDirectory(documentDir.resolve("chapters"));
		Files.writeString(documentDir.resolve("document.properties"), "source.dir=chapters\nlanguages=ro\ndocument.title=Manual\n");
		Files.writeString(documentDir.resolve("chapters/01-intro.md"), "# Intro\n");
		Files.writeString(documentDir.resolve("chapters/02-usage.md"), "# Usage\n");
		List<String> prompts = Collections.synchronizedList(new ArrayList<>());
		Translator translator = new Translator((prompt, temperature) -> {
			prompts.add(prompt);
			return prompt.substring(prompt.indexOf("\n\n") + 2);
		}, 1, List.of(), documentDir.resolve("chapters/02-usage.md").toFile());

		// WHEN
		translator.execute(documentDir.toFile());

		// THEN
		assertThat(prompts, hasSize(1));
		assertThat(prompts.get(0), containsString("# Usage"));
		assertThat(Files.isRegularFile(documentDir.resolve("chapters/02-usage_ro.md")), equalTo(true));
		assertThat(Files.exists(documentDir.resolve("chapters/01-intro_ro.md")), equalTo(false));
		assertThat(Files.exists(documentDir.resolve("document_ro.properties")), equalTo(false));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenSourceFile_WhenClean_ThenDeleteOnlyThatFileTranslations() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.writeString(documentDir.resolve("document.properties"), "languages=ro, de\n");
		for (String file : new String[] { "01-intro.md", "01-intro_ro.md", "01-intro_de.md", "02-usage.md", "02-usage_ro.md" }) {
			Files.writeString(documentDir.resolve(file), "content");
		}
		Translator translator = new Translator(List.of(), documentDir.resolve("01-intro.md").toFile());

		// WHEN
		translator.clean(documentDir.toFile());

		// THEN
		assertThat(Files.exists(documentDir.resolve("01-intro_ro.md")), equalTo(false));
		assertThat(Files.exists(documentDir.resolve("01-intro_de.md")), equalTo(false));
		assertThat(Files.isRegularFile(documentDir.resolve("01-intro.md")), equalTo(true));
		assertThat(Files.isRegularFile(documentDir.resolve("02-usage_ro.md")), equalTo(true));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenTranslationOrUnsupportedSourceFile_WhenExecute_ThenThrow() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.writeString(documentDir.resolve("document.properties"), "languages=ro\n");
		Files.writeString(documentDir.resolve("01-intro_ro.md"), "# Intro\n");
		Files.writeString(documentDir.resolve("image.png"), "png");
		CompletionClient client = (prompt, temperature) -> prompt;

		// WHEN
		String translationMessage = org.junit.Assert.assertThrows(IllegalArgumentException.class,
				() -> new Translator(client, 1, List.of(), documentDir.resolve("01-intro_ro.md").toFile()).execute(documentDir.toFile())).getMessage();
		String unsupportedMessage = org.junit.Assert.assertThrows(IllegalArgumentException.class,
				() -> new Translator(client, 1, List.of(), documentDir.resolve("image.png").toFile()).execute(documentDir.toFile())).getMessage();

		// THEN
		assertThat(translationMessage, containsString("Source file is a translation"));
		assertThat(unsupportedMessage, containsString("Source file is not Markdown or properties"));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenOnlyProjectProperties_WhenExecute_ThenSkipDocumentPropertiesAndDeleteStaleTranslation() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.writeString(documentDir.resolve("document.properties"), "# settings\nlanguages=ro\n");
		Files.writeString(documentDir.resolve("document.md"), "# Intro\n");
		Files.writeString(documentDir.resolve("document_ro.properties"), "document.title=Vechi\n");
		List<String> prompts = Collections.synchronizedList(new ArrayList<>());
		Translator translator = new Translator((prompt, temperature) -> {
			prompts.add(prompt);
			return prompt.substring(prompt.indexOf("\n\n") + 2);
		}, 1);

		// WHEN
		translator.execute(documentDir.toFile());

		// THEN
		assertThat(prompts, hasSize(1));
		assertThat(prompts.get(0), containsString("markdown text to Romanian"));
		assertThat(Files.isRegularFile(documentDir.resolve("document_ro.md")), equalTo(true));
		assertThat(Files.exists(documentDir.resolve("document_ro.properties")), equalTo(false));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenSourceDirAndLanguages_WhenExecute_ThenWriteTranslationPerLanguageBesideSources() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.createDirectory(documentDir.resolve("chapters"));
		Files.writeString(documentDir.resolve("document.properties"), "source.dir=chapters\nlanguages=ro, de\ndocument.title=Manual\n");
		Files.writeString(documentDir.resolve("chapters/01-intro.md"), "# Intro\n");
		Files.writeString(documentDir.resolve("chapters/01-intro_ro.md"), "# Old\n");
		makeOlder(documentDir.resolve("chapters/01-intro_ro.md"));
		List<String> prompts = Collections.synchronizedList(new ArrayList<>());
		Translator translator = new Translator((prompt, temperature) -> {
			prompts.add(prompt);
			return prompt.substring(prompt.indexOf("\n\n") + 2);
		}, 1);

		// WHEN
		translator.execute(documentDir.toFile());

		// THEN
		// existing translation is not used as source; missing revisions file is skipped
		assertThat(prompts, hasSize(4));
		assertThat(prompts.get(0), containsString("markdown text to Romanian"));
		assertThat(prompts.get(3), containsString("Java properties text to German"));
		// project properties are not translated
		assertThat(prompts.get(3), not(containsString("languages")));
		assertThat(Files.readString(documentDir.resolve("document_de.properties")), equalTo("document.title=Manual\n"));
		for (String file : new String[] { "chapters/01-intro_ro.md", "chapters/01-intro_de.md", "document_ro.properties", "document_de.properties" }) {
			assertThat(file, Files.isRegularFile(documentDir.resolve(file)), equalTo(true));
		}
		assertThat(Files.readString(documentDir.resolve("chapters/01-intro_ro.md")), equalTo("# Intro\n"));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenLanguageWithoutSourceDirAndExistingTranslation_WhenExecute_ThenTranslateOnlyEnglishSources() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.writeString(documentDir.resolve("document.properties"), "languages=ro\n");
		Files.writeString(documentDir.resolve("01-intro.md"), "# Intro\n");
		Files.writeString(documentDir.resolve("01-intro_ro.md"), "# Old\n");
		makeOlder(documentDir.resolve("01-intro_ro.md"));
		List<String> prompts = Collections.synchronizedList(new ArrayList<>());
		Translator translator = new Translator((prompt, temperature) -> {
			prompts.add(prompt);
			return prompt.substring(prompt.indexOf("\n\n") + 2);
		}, 1);

		// WHEN
		translator.execute(documentDir.toFile());

		// THEN
		assertThat(prompts, hasSize(1));
		assertThat(prompts.get(0), containsString("markdown text to Romanian"));
		assertThat(Files.readString(documentDir.resolve("01-intro_ro.md")), equalTo("# Intro\n"));
		assertThat(Files.exists(documentDir.resolve("01-intro_ro_ro.md")), equalTo(false));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenUpToDateAndStaleTranslations_WhenExecute_ThenTranslateOnlyMissingOrStale() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.writeString(documentDir.resolve("document.properties"), "languages=ro, de\n");
		Files.writeString(documentDir.resolve("01-intro.md"), "# Intro\n");
		Files.writeString(documentDir.resolve("02-usage.md"), "# Usage\n");
		// up to date: written after source
		Files.writeString(documentDir.resolve("01-intro_ro.md"), "# Introducere\n");
		// stale: source modified after translation was written
		Files.writeString(documentDir.resolve("02-usage_ro.md"), "# Vechi\n");
		makeOlder(documentDir.resolve("02-usage_ro.md"));
		List<String> prompts = Collections.synchronizedList(new ArrayList<>());
		Translator translator = new Translator((prompt, temperature) -> {
			prompts.add(prompt);
			return prompt.substring(prompt.indexOf("\n\n") + 2);
		}, 1);

		// WHEN
		translator.execute(documentDir.toFile());

		// THEN
		// stale 02-usage to Romanian and missing both to German
		assertThat(prompts, hasSize(3));
		assertThat(Files.readString(documentDir.resolve("01-intro_ro.md")), equalTo("# Introducere\n"));
		assertThat(Files.readString(documentDir.resolve("02-usage_ro.md")), equalTo("# Usage\n"));
		assertThat(Files.isRegularFile(documentDir.resolve("01-intro_de.md")), equalTo(true));
		assertThat(Files.isRegularFile(documentDir.resolve("02-usage_de.md")), equalTo(true));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenUpToDateSourceFile_WhenExecute_ThenTranslateNothingAndDoNotThrow() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.writeString(documentDir.resolve("document.properties"), "languages=ro\n");
		Files.writeString(documentDir.resolve("01-intro.md"), "# Intro\n");
		Files.writeString(documentDir.resolve("01-intro_ro.md"), "# Introducere\n");
		Translator translator = new Translator((prompt, temperature) -> {
			throw new AssertionError("Unexpected translation");
		}, 1, List.of(), documentDir.resolve("01-intro.md").toFile());

		// WHEN
		translator.execute(documentDir.toFile());

		// THEN
		assertThat(Files.readString(documentDir.resolve("01-intro_ro.md")), equalTo("# Introducere\n"));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenNoLanguages_WhenExecute_ThenThrow() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.writeString(documentDir.resolve("01-intro.md"), "# Intro\n");
		Translator translator = new Translator((prompt, temperature) -> prompt, 1);

		// WHEN
		IllegalArgumentException exception = org.junit.Assert.assertThrows(IllegalArgumentException.class, () -> translator.execute(documentDir.toFile()));

		// THEN
		assertThat(exception.getMessage(), containsString("defaults.properties"));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenEmptyLanguages_WhenExecute_ThenThrow() throws Exception {
		// GIVEN
		Path documentDir = Files.createTempDirectory("TranslatorTest");
		Files.writeString(documentDir.resolve("document.properties"), "languages=\n");
		Translator translator = new Translator((prompt, temperature) -> prompt, 1);

		// WHEN
		IllegalArgumentException exception = org.junit.Assert.assertThrows(IllegalArgumentException.class, () -> translator.execute(documentDir.toFile()));

		// THEN
		assertThat(exception.getMessage(), containsString("languages"));
		try (Stream<Path> paths = Files.walk(documentDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenLanguageTags_WhenLanguageName_ThenReturnEnglishName() {
		assertThat(Translator.languageName("ro"), equalTo("Romanian"));
		assertThat(Translator.languageName("de"), equalTo("German"));
		assertThat(Translator.languageName("xx"), equalTo("xx"));
	}

	@Test
	public void GivenChunks_WhenTranslate_ThenJoinTranslationsWithBlankLineAndSourceLineSeparator() throws Exception {
		// GIVEN
		List<String> prompts = Collections.synchronizedList(new ArrayList<>());
		String paragraph = "x".repeat(Chunks.CHUNK_LENGTH);
		Translator translator = new Translator((prompt, temperature) -> {
			prompts.add(prompt);
			return "  translated " + (prompt.endsWith("short") ? "short" : "long") + "\n";
		}, 4);

		// WHEN
		String translation = translator.translate(paragraph + "\r\n\r\nshort\r\n", "markdown", "ro");

		// THEN
		assertThat(prompts, hasSize(2));
		assertThat(prompts.get(0), containsString("Translate this English markdown text to Romanian"));
		assertThat(translation, equalTo("translated long\r\n\r\ntranslated short\r\n"));
	}

	@Test
	public void GivenTableLongerThanChunk_WhenTranslate_ThenJoinTableChunksWithLineSeparator() throws Exception {
		// GIVEN
		String row = "| " + "x".repeat(Chunks.CHUNK_LENGTH / 2) + " |";
		String table = row + "\r\n" + row + "\r\n" + row;
		Translator translator = new Translator((prompt, temperature) -> prompt.substring(prompt.lastIndexOf("\n\n") + 2).replace('x', 'y'), 1);

		// WHEN
		String translation = translator.translate(table + "\r\n", "markdown", "ro");

		// THEN
		assertThat(translation, equalTo(table.replace('x', 'y') + "\r\n"));
	}

	@Test
	public void GivenTranslationWithLfAndArtifacts_WhenTranslate_ThenRepairAndUseSourceLineSeparator() throws Exception {
		// GIVEN
		Translator translator = new Translator((prompt, temperature) -> "| a |\n\\\\| b |\n/ - c\n", 1);

		// WHEN
		String translation = translator.translate("| A |\r\n| B |\r\n- C\r\n", "markdown", "ro");

		// THEN
		assertThat(translation, equalTo("| a |\r\n| b |\r\n- c\r\n"));
	}

	@Test
	public void GivenTranslationMissingTableRow_WhenTranslate_ThenRetry() throws Exception {
		// GIVEN
		// first translation drops a row
		AtomicInteger calls = new AtomicInteger();
		Translator translator = new Translator((prompt, temperature) -> calls.incrementAndGet() == 1 ? "| a |" : "| a |\n| b |", 1);

		// WHEN
		String translation = translator.translate("| A |\n| B |", "markdown", "ro");

		// THEN
		assertThat(calls.get(), equalTo(2));
		assertThat(translation, equalTo("| a |\n| b |\n"));
	}

	@Test
	public void GivenTranslationWithAlteredIdentifier_WhenTranslate_ThenRetry() throws Exception {
		// GIVEN
		// first translation alters an identifier beyond letter case, as Gemma 4 does sometimes
		List<String> prompts = Collections.synchronizedList(new ArrayList<>());
		Translator translator = new Translator((prompt, temperature) -> {
			prompts.add(prompt);
			return prompts.size() == 1 ? "| nou | Q-rel-1 | ADR-0011 |" : prompts.size() == 2 ? "| nou | Q-RET-1 | ADR-0 |" : "| nou | Q-ret-1 | ADR-0011 |";
		}, 1);

		// WHEN
		String translation = translator.translate("| new | Q-RET-1 | ADR-0011 |", "markdown", "ro");

		// THEN
		// retries list identifiers missing from any previous attempt; last translation has identifier case restored by repair
		assertThat(prompts, contains( //
				"Translate this English markdown text to Romanian:\n\n| new | Q-RET-1 | ADR-0011 |", //
				"Translate this English markdown text to Romanian. Keep these identifiers exactly as written: Q-RET-1.\n\n| new | Q-RET-1 | ADR-0011 |", //
				"Translate this English markdown text to Romanian. Keep these identifiers exactly as written: Q-RET-1, ADR-0011.\n\n| new | Q-RET-1 | ADR-0011 |"));
		assertThat(translation, equalTo("| nou | Q-RET-1 | ADR-0011 |\n"));
	}

	@Test
	public void GivenTranslationAlwaysDifferent_WhenTranslate_ThenRetryWithHigherTemperatureAndUseLastAttempt() throws Exception {
		// GIVEN
		List<Float> temperatures = Collections.synchronizedList(new ArrayList<>());
		Translator translator = new Translator((prompt, temperature) -> {
			temperatures.add(temperature);
			return "attempt " + temperatures.size();
		}, 1);

		// WHEN
		String translation = translator.translate("# Title", "markdown", "ro");

		// THEN
		assertThat(temperatures, contains(0.2F, 0.5F, 0.8F));
		assertThat(translation, equalTo("attempt 3\n"));
	}

	@Test
	public void GivenChunksCompletingOutOfOrder_WhenTranslate_ThenKeepSourceOrderAndRunInParallel() throws Exception {
		// GIVEN
		// eight chunks where earlier chunks complete later
		StringBuilder text = new StringBuilder();
		for (int i = 0; i < 8; ++i) {
			text.append(i).append("x".repeat(Chunks.CHUNK_LENGTH)).append("\n\n");
		}
		AtomicInteger running = new AtomicInteger();
		AtomicInteger maxRunning = new AtomicInteger();
		Translator translator = new Translator((prompt, temperature) -> {
			maxRunning.accumulateAndGet(running.incrementAndGet(), Math::max);
			int index = prompt.charAt(prompt.indexOf("\n\n") + 2) - '0';
			Thread.sleep(10L * (8 - index));
			running.decrementAndGet();
			return "t" + index;
		}, 3);

		// WHEN
		String translation = translator.translate(text.toString(), "markdown", "ro");

		// THEN
		assertThat(translation, equalTo("t0\n\nt1\n\nt2\n\nt3\n\nt4\n\nt5\n\nt6\n\nt7\n"));
		assertThat(maxRunning.get(), equalTo(3));
	}

	@Test
	public void GivenFailingChunk_WhenTranslate_ThenThrowChunkFailure() {
		// GIVEN
		String text = "a".repeat(Chunks.CHUNK_LENGTH) + "\n\n" + "b".repeat(Chunks.CHUNK_LENGTH);
		Translator translator = new Translator((prompt, temperature) -> {
			if (prompt.endsWith("b")) {
				throw new IOException("Translation service not reachable");
			}
			return "ok";
		}, 4);

		// WHEN
		IOException exception = assertThrows(() -> {
			try {
				translator.translate(text, "markdown", "ro");
			} catch (InterruptedException e) {
				throw new AssertionError(e);
			}
		});

		// THEN
		assertThat(exception.getMessage(), equalTo("Translation service not reachable"));
	}

	@Test
	public void GivenTruncatedChunk_WhenTranslate_ThenTranslateChunkHalves() throws Exception {
		// GIVEN
		String text = "# Tools\n\n| a |\n| b |\n\nend";
		List<String> chunks = Collections.synchronizedList(new ArrayList<>());
		Translator translator = new Translator((prompt, temperature) -> {
			String chunk = prompt.substring(prompt.indexOf("\n\n") + 2);
			chunks.add(chunk);
			if (chunk.contains("| a |") && chunk.contains("end")) {
				throw new TruncatedResponseException();
			}
			return chunk.toUpperCase();
		}, 1);

		// WHEN
		String translation = translator.translate(text, "markdown", "ro");

		// THEN
		assertThat(translation, equalTo("# TOOLS\n\n| A |\n| B |\n\nEND\n"));
		assertThat(chunks, contains(text, "# Tools", "| a |\n| b |", "end"));
	}

	@Test
	public void GivenTruncatedSingleLine_WhenTranslate_ThenThrowTruncated() {
		// GIVEN
		Translator translator = new Translator((prompt, temperature) -> {
			throw new TruncatedResponseException();
		}, 1);

		// WHEN
		IOException exception = assertThrows(() -> {
			try {
				translator.translate("# Tools", "markdown", "ro");
			} catch (InterruptedException e) {
				throw new AssertionError(e);
			}
		});

		// THEN
		assertThat(exception, instanceOf(TruncatedResponseException.class));
	}

	/** Set file last modified time one minute in the past, i.e. before sources written by test. */
	private static void makeOlder(Path file) throws IOException {
		Files.setLastModifiedTime(file, FileTime.fromMillis(System.currentTimeMillis() - 60_000));
	}

	private interface Action {
		void run() throws IOException;
	}

	private static IOException assertThrows(Action action) {
		try {
			action.run();
		} catch (IOException e) {
			return e;
		}
		throw new AssertionError("Expected IOException");
	}
}
