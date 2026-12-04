package com.jslib.md.translate;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;

import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

/**
 * Translation with a real model, run by <code>mvn verify -Pintegration</code>, never by default build. Base URL is
 * {@value #DEFAULT_BASE_URL} unless overridden by <code>OPENAI_BASE_URL</code> system property, e.g.
 * <code>-DOPENAI_BASE_URL=http://localhost:8080/v1</code>; the server loaded model is used. Translations are written to
 * <code>target/integration</code> for review.
 */
public class TranslatorIT {
	private static final String DEFAULT_BASE_URL = "http://jarvis.local/v1";
	private static final int PARALLEL = 4;

	/** Link targets, e.g. <code>](../dir/file.md)</code>, are paths and must not be translated. */
	private static final Pattern LINK_TARGET = Pattern.compile("\\]\\(([^)]*)\\)");
	/** Requirement, quality, legacy behavior and decision identifiers, e.g. REQ-RET-01, Q-RET-1, LB-D-34, ADR-0011. */
	private static final Pattern IDENTIFIER = Pattern.compile("\\b(?:REQ-[A-Z]+-\\d+|Q-[A-Z]+-\\d+|LB-[A-Z]-\\d+|ADR-\\d+)\\b");
	private static final Pattern HTML_COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
	/**
	 * Replacement character and control characters other than line breaks; model emits them sometimes inside a word,
	 * e.g. <code>ADR-0&#xFFFD;011</code> or <code>ADR-0&#x9;011</code>.
	 */
	private static final Pattern GARBAGE = Pattern.compile("[\\x{FFFD}\\p{Cc}&&[^\\r\\n]]");

	/** Model alters identifiers, e.g. inserts garbage characters, changes letter case or drops them. */
	@Test
	public void GivenAlteredIdentifiersChapter_WhenTranslateToRomanian_ThenKeepMarkdownStructure() throws Exception {
		assertTranslation("altered-identifiers");
	}

	/**
	 * Model degenerates on a chunk, repeating white spaces up to tokens limit whatever temperature, and alters link
	 * targets.
	 */
	@Test
	public void GivenWhitespaceRunawayChapter_WhenTranslateToRomanian_ThenKeepMarkdownStructure() throws Exception {
		assertTranslation("whitespace-runaway");
	}

	/** Translate integration resource to Romanian, save it for review and check nothing but prose changed. */
	private static void assertTranslation(String name) throws Exception {
		// GIVEN
		String source = resource("integration/" + name + ".md");
		Translator translator = new Translator(client(), PARALLEL);

		// WHEN
		String translation = translator.translate(source, "markdown", "ro");

		// THEN
		save(name + "_ro.md", translation);
		List<String> problems = new ArrayList<>();
		String difference = StructureCheck.difference(source, translation);
		if (difference != null) {
			problems.add("structure: " + difference);
		}
		compare(problems, "link targets", LINK_TARGET, source, translation);
		compare(problems, "identifiers", IDENTIFIER, source, translation);
		compare(problems, "HTML comments", HTML_COMMENT, source, translation);
		garbage(problems, translation);
		assertThat(problems, empty());
	}

	private static CompletionClient client() {
		String baseUrl = System.getProperty("OPENAI_BASE_URL", DEFAULT_BASE_URL);
		return new OpenAiClient(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(), baseUrl, null, null);
	}

	/** Add a problem if pattern matches, in order, differ between source and translation. */
	private static void compare(List<String> problems, String name, Pattern pattern, String source, String translation) {
		List<String> sourceMatches = matches(pattern, source);
		List<String> translationMatches = matches(pattern, translation);
		if (!sourceMatches.equals(translationMatches)) {
			List<String> missing = new ArrayList<>(sourceMatches);
			translationMatches.forEach(missing::remove);
			List<String> added = new ArrayList<>(translationMatches);
			sourceMatches.forEach(added::remove);
			problems.add(String.format("%s: missing %s, added %s%s", name, missing, added,
					missing.isEmpty() && added.isEmpty() ? ", order changed" : ""));
		}
	}

	/** Add a problem for every line with replacement or control characters, shown as code points, e.g. U+FFFD. */
	private static void garbage(List<String> problems, String translation) {
		translation.lines().filter(line -> GARBAGE.matcher(line).find()).forEach(line -> {
			Matcher matcher = GARBAGE.matcher(line);
			StringBuilder escaped = new StringBuilder();
			while (matcher.find()) {
				matcher.appendReplacement(escaped, Matcher.quoteReplacement(String.format("U+%04X",(int) matcher.group().charAt(0))));
			}
			matcher.appendTail(escaped);
			problems.add("garbage characters: " + escaped);
		});
	}

	private static List<String> matches(Pattern pattern, String text) {
		List<String> matches = new ArrayList<>();
		Matcher matcher = pattern.matcher(text);
		while (matcher.find()) {
			matches.add(matcher.group());
		}
		return matches;
	}

	private static String resource(String name) throws IOException {
		try (InputStream stream = TranslatorIT.class.getClassLoader().getResourceAsStream(name)) {
			if (stream == null) {
				throw new IOException("Missing test resource " + name);
			}
			return new String(stream.readAllBytes(), UTF_8);
		}
	}

	private static void save(String name, String text) throws IOException {
		Path dir = Path.of("target", "integration");
		Files.createDirectories(dir);
		Files.writeString(dir.resolve(name), text, UTF_8);
	}
}
