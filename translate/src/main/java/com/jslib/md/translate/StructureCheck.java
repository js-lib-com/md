package com.jslib.md.translate;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.MatchResult;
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

	/** Inline link target, e.g. <code>../dir/file.md#anchor</code> from <code>[text](../dir/file.md#anchor)</code>. */
	private static final Pattern LINK_TARGET = Pattern.compile("\\]\\(([^)]*)\\)");
	private static final Pattern NON_BLANK_LINE_TEXT = Pattern.compile("(?m)^.*\\S.*$");

	/**
	 * Remove known model artifacts from translation: inserted characters that are not in source, identifiers with
	 * changed letter case, line artifacts, unless source has lines that look like line artifacts, and altered link
	 * targets.
	 */
	static String repair(String source, String translation) {
		String repaired = restoreIdentifiers(source, removeCharacterArtifacts(source, translation));
		if (!SOURCE_LINE_PREFIX.matcher(source).find()) {
			repaired = LINE_ARTIFACT.matcher(repaired).replaceAll("");
			repaired = LINE_PREFIX_ARTIFACT.matcher(repaired).replaceAll("$1");
		}
		// after line artifacts removal, since link targets are restored by line
		return restoreLinkTargets(source, repaired);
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
	 * Restore source link targets that translation altered, since link targets are paths, not text, e.g.
	 * <code>10-maintainally.md</code> or <code>../0exe/06-architecture</code>. Lines are paired in order, so only if
	 * translation has as many non-blank lines as source; on a line with as many link targets as source line, targets
	 * that are not source line targets are replaced, in order, by source line targets translation line lacks. Targets
	 * reordered by translation are kept.
	 */
	private static String restoreLinkTargets(String source, String translation) {
		List<String> sourceLines = NON_BLANK_LINE_TEXT.matcher(source).results().map(MatchResult::group).toList();
		if (sourceLines.size() != NON_BLANK_LINE_TEXT.matcher(translation).results().count()) {
			return translation;
		}
		int[] lineIndex = { 0 };
		return NON_BLANK_LINE_TEXT.matcher(translation).replaceAll(line -> {
			List<String> sourceTargets = linkTargets(sourceLines.get(lineIndex[0]++));
			String translationLine = line.group();
			List<String> translationTargets = linkTargets(translationLine);
			if (sourceTargets.isEmpty() || sourceTargets.size() != translationTargets.size()) {
				return Matcher.quoteReplacement(translationLine);
			}
			// source targets translation line does not have, in source order, for altered targets in translation order
			List<String> unusedTargets = new ArrayList<>(sourceTargets);
			translationTargets.forEach(unusedTargets::remove);
			Iterator<String> unused = unusedTargets.iterator();
			List<String> keptTargets = new ArrayList<>(sourceTargets);
			String restored = LINK_TARGET.matcher(translationLine).replaceAll(link -> {
				String target = keptTargets.remove(link.group(1)) ? link.group(1) : unused.next();
				return Matcher.quoteReplacement("](" + target + ")");
			});
			return Matcher.quoteReplacement(restored);
		});
	}

	private static List<String> linkTargets(String text) {
		return LINK_TARGET.matcher(text).results().map(match -> match.group(1)).toList();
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
		List<String> sourceTargets = new ArrayList<>(linkTargets(source));
		List<String> alteredTargets = new ArrayList<>(linkTargets(translation));
		alteredTargets.removeIf(sourceTargets::remove);
		if (!alteredTargets.isEmpty()) {
			differences.add("altered link targets " + String.join(", ", alteredTargets));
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
