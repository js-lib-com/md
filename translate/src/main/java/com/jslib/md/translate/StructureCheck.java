package com.jslib.md.translate;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Markdown structure checks and repairs for model translations. Local models occasionally damage Markdown structure,
 * e.g. drop a table row or prefix a line with garbage.
 */
final class StructureCheck {
	/**
	 * Garbage model emits sometimes at line start, before a Markdown marker: backslashes or a slash, e.g.
	 * <code>\\| cell |</code> or <code>/ - item</code>.
	 */
	private static final Pattern LINE_PREFIX_ARTIFACT = Pattern.compile("(?m)^([ \\t]*)(?:\\\\+ ?|/ )(?=[|#*-]|\\d+\\. )");

	/** Lines starting with backslash or slash in source, in which case line prefix artifacts are not repaired. */
	private static final Pattern SOURCE_LINE_PREFIX = Pattern.compile("(?m)^[ \\t]*[\\\\/]");

	/** Line with only backslashes or a slash, model emits sometimes between list items or table rows. */
	private static final Pattern LINE_ARTIFACT = Pattern.compile("(?m)^[ \\t]*(?:\\\\+|/)[ \\t]*(?:\\R|$)");

	/** Translation keeps source lines, so a different count means inserted garbage or merged lines. */
	private static final Pattern NON_BLANK_LINE = Pattern.compile("(?m)^[ \\t]*\\S");
	private static final Pattern HEADING = Pattern.compile("(?m)^#+ ");
	private static final Pattern TABLE_ROW = Pattern.compile("(?m)^[ \\t]*\\|");
	private static final Pattern LIST_ITEM = Pattern.compile("(?m)^[ \\t]*(?:[-*+]|\\d+\\.) ");

	private StructureCheck() {
	}

	/**
	 * Replacement character and control characters other than line breaks, model inserts sometimes inside a word, e.g.
	 * <code>ADR-0&#xFFFD;011</code> or <code>ADR-0&#x9;011</code> for <code>ADR-0011</code>. Server sends them as
	 * valid UTF-8, so they are model output, not an encoding error.
	 */
	private static final Pattern CHARACTER_ARTIFACT = Pattern.compile("[\\x{FFFD}\\p{Cc}&&[^\\r\\n]]");

	/**
	 * Identifier: upper case letters and digits groups joined by hyphens, with at least one letter and one digit, e.g.
	 * <code>REQ-RET-01</code>, <code>Q-RET-1</code> or <code>ADR-0011</code>, but not dates, e.g.
	 * <code>2023-09-29</code>, which translation may format by language. Not part of a longer word or identifier.
	 */
	private static final Pattern IDENTIFIER = Pattern.compile("(?<![\\w-])(?=[A-Z0-9-]*\\d)(?=[A-Z0-9-]*[A-Z])[A-Z0-9]+(?:-[A-Z0-9]+)+(?![\\w-])");

	/**
	 * Remove known model artifacts from translation: inserted characters that are not in source, identifiers with
	 * changed letter case and line artifacts, unless source has lines that look like line artifacts.
	 */
	static String repair(String source, String translation) {
		String repaired = restoreIdentifiers(source, removeCharacterArtifacts(source, translation));
		if (SOURCE_LINE_PREFIX.matcher(source).find()) {
			return repaired;
		}
		repaired = LINE_ARTIFACT.matcher(repaired).replaceAll("");
		return LINE_PREFIX_ARTIFACT.matcher(repaired).replaceAll("$1");
	}

	/**
	 * Remove replacement and control characters that source does not have; a character found in source, e.g. tab
	 * indentation, is kept since translation may legitimately reproduce it. Removed, not replaced, since model inserts
	 * them besides the source characters.
	 */
	private static String removeCharacterArtifacts(String source, String translation) {
		return CHARACTER_ARTIFACT.matcher(translation).replaceAll(match -> source.contains(match.group()) ? match.group() : "");
	}

	/**
	 * Restore source identifiers that translation has with different letter case, e.g. <code>Q-ret-1</code> to
	 * <code>Q-RET-1</code>, since identifiers are not translated. Only whole words are restored, so that
	 * <code>q-ret-10</code> is not taken for <code>Q-RET-1</code>.
	 */
	private static String restoreIdentifiers(String source, String translation) {
		Set<String> identifiers = new LinkedHashSet<>();
		IDENTIFIER.matcher(source).results().forEach(match -> identifiers.add(match.group()));
		String restored = translation;
		for (String identifier : identifiers) {
			Pattern pattern = Pattern.compile("(?<![\\w-])" + Pattern.quote(identifier) + "(?![\\w-])", Pattern.CASE_INSENSITIVE);
			restored = pattern.matcher(restored).replaceAll(Matcher.quoteReplacement(identifier));
		}
		return restored;
	}

	/**
	 * Describe Markdown structure difference between source and translation, including source identifiers missing from
	 * translation, or null if same structure. Translation is expected to be already repaired, see
	 * {@link #repair(String, String)}, so that identifiers with changed letter case are not reported.
	 */
	static String difference(String source, String translation) {
		List<String> differences = new ArrayList<>();
		compare(differences, "lines", NON_BLANK_LINE, source, translation);
		compare(differences, "headings", HEADING, source, translation);
		compare(differences, "table rows", TABLE_ROW, source, translation);
		compare(differences, "list items", LIST_ITEM, source, translation);
		List<String> missing = missingIdentifiers(source, translation);
		if (!missing.isEmpty()) {
			differences.add("missing identifiers " + String.join(", ", missing));
		}
		return differences.isEmpty() ? null : String.join(", ", differences);
	}

	/**
	 * Source identifiers not found in translation, in source order, counting occurrences, e.g. an identifier twice in
	 * source and once in translation is missing once. Model alters identifiers sometimes, e.g. <code>Q-rel-1</code>
	 * for <code>Q-RET-1</code>, or drops them.
	 */
	static List<String> missingIdentifiers(String source, String translation) {
		List<String> missing = new ArrayList<>();
		IDENTIFIER.matcher(source).results().forEach(match -> missing.add(match.group()));
		IDENTIFIER.matcher(translation).results().forEach(match -> missing.remove(match.group()));
		return missing;
	}

	private static void compare(List<String> differences, String name, Pattern pattern, String source, String translation) {
		long sourceCount = pattern.matcher(source).results().count();
		long translationCount = pattern.matcher(translation).results().count();
		if (sourceCount != translationCount) {
			differences.add(String.format("%d %s instead of %d", translationCount, name, sourceCount));
		}
	}
}
