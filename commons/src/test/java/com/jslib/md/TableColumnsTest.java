package com.jslib.md;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.lessThanOrEqualTo;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class TableColumnsTest {
	@Test
	public void GivenShortWords_WhenLines_ThenGreedyWordWrap() {
		// GIVEN
		String text = "aaa bbb ccc dd";

		// WHEN
		int wide = TableColumns.lines(text, 14);
		int narrow = TableColumns.lines(text, 7);
		int tight = TableColumns.lines(text, 6);

		// THEN
		assertThat(wide, equalTo(1));
		// "aaa bbb" and "ccc dd"
		assertThat(narrow, equalTo(2));
		// "aaa", "bbb" and "ccc dd"
		assertThat(tight, equalTo(3));
	}

	@Test
	public void GivenWordLongerThanWidth_WhenLines_ThenBreakWord() {
		// GIVEN
		// "a", then 12 characters word on 3 lines of 5 with tail "xx" followed by " b"
		String text = "a " + "x".repeat(12) + " b";

		// WHEN
		int lines = TableColumns.lines(text, 5);

		// THEN
		assertThat(lines, equalTo(4));
	}

	@Test
	public void GivenLineBreaksAndEmptyText_WhenLines_ThenCountEveryLine() {
		// GIVEN
		String text = "first\n\nthird";

		// WHEN
		int lines = TableColumns.lines(text, 10);
		int empty = TableColumns.lines("", 10);

		// THEN
		assertThat(lines, equalTo(3));
		assertThat(empty, equalTo(1));
	}

	@Test
	public void GivenTextFittingTable_WhenWidths_ThenShareProportionallyWithLongestLine() {
		// GIVEN
		// longest lines 4 and 19; every cell fits on one line at minimal width plus some
		List<List<String>> rows = Arrays.asList(Arrays.asList("Name", "Description"), Arrays.asList(" a ", "long long long text"));

		// WHEN
		int[] widths = TableColumns.widths(rows, 100, 0);

		// THEN
		assertThat(Arrays.stream(widths).sum(), equalTo(100));
		assertThat(widths[0] >= 4, equalTo(true));
		assertThat(widths[1] >= 19, equalTo(true));
		assertThat(widths[1] > 3 * widths[0], equalTo(true));
	}

	@Test
	public void GivenColumnWithFewLongCells_WhenWidths_ThenAvoidTallNarrowCells() {
		// GIVEN
		// first column is mostly short codes but two cells hold long sentences; old average based fit made it narrow
		String sentence = "this cell holds a rather long explanation that would wrap into a tall and narrow block of text";
		List<List<String>> rows = Arrays.asList( //
				Arrays.asList("Code", "Description"), //
				Arrays.asList("A1", "short description of the item"), //
				Arrays.asList("A2", "another short description"), //
				Arrays.asList("A3", "yet another short one"), //
				Arrays.asList(sentence, "x"), //
				Arrays.asList(sentence, "y"));

		// WHEN
		int[] widths = TableColumns.widths(rows, 80, 10);

		// THEN
		// long cells get width enough to stay low, the other column still fits its text on one line
		assertThat(TableColumns.lines(sentence, widths[0]), lessThanOrEqualTo(2));
		assertThat(TableColumns.lines("short description of the item", widths[1]), equalTo(1));
	}

	@Test
	public void GivenLongWord_WhenWidths_ThenColumnFitsWord() {
		// GIVEN
		String identifier = "com.jslib.md.TableColumnsIdentifier";
		List<List<String>> rows = Arrays.asList( //
				Arrays.asList("Class", "Description"), //
				Arrays.asList(identifier, "words words words words words words words words words words words words words words"));

		// WHEN
		int[] widths = TableColumns.widths(rows, 80, 10);

		// THEN
		assertThat(widths[0], greaterThanOrEqualTo(identifier.length()));
	}

	@Test
	public void GivenMinPercent_WhenWidths_ThenNoWrappingColumnNarrower() {
		// GIVEN
		String words = "word ".repeat(40);
		List<List<String>> rows = Arrays.asList(Arrays.asList("some text longer than minimal width of forty characters", words + words + words));

		// WHEN
		int[] widths = TableColumns.widths(rows, 100, 40);

		// THEN
		assertThat(widths, equalTo(new int[] { 40, 60 }));
	}

	@Test
	public void GivenIndexColumn_WhenWidths_ThenKeepLongestLinePlusSlack() {
		// GIVEN
		// index column longest line is 2, less than minimal width of 10 characters
		List<List<String>> rows = Arrays.asList( //
				Arrays.asList("#", "Name", "Description"), //
				Arrays.asList("1", "first", "short"), //
				Arrays.asList("12", "second", "short too"));

		// WHEN
		int[] widths = TableColumns.widths(rows, 100, 10);

		// THEN
		// all cells fit; index column takes its longest line plus one character slack, width left goes to other columns
		assertThat(widths[0], equalTo(3));
		assertThat(Arrays.stream(widths).sum(), equalTo(100));
	}

	@Test
	public void GivenMinPercentTooLargeForColumnsCount_WhenWidths_ThenEqualWidths() {
		// GIVEN
		String words = "word ".repeat(100);
		List<List<String>> rows = Arrays.asList(Arrays.asList(words, words, words + words));

		// WHEN
		int[] widths = TableColumns.widths(rows, 90, 50);

		// THEN
		assertThat(widths, equalTo(new int[] { 30, 30, 30 }));
	}

	@Test
	public void GivenTextLength_WhenSlack_ThenOneCharacterPlusOnePerTen() {
		assertThat(TableColumns.slack(0), equalTo(1));
		assertThat(TableColumns.slack(9), equalTo(1));
		assertThat(TableColumns.slack(10), equalTo(2));
		assertThat(TableColumns.slack(25), equalTo(3));
	}

	@Test
	public void GivenCompactColumnSlackOverMinWidth_WhenWidths_ThenCapAtMinWidth() {
		// GIVEN
		// longest line 9 plus slack 1 reaches minimal width of 10
		String words = "word ".repeat(100);
		List<List<String>> rows = Arrays.asList(Arrays.asList("123456789", words));

		// WHEN
		int[] widths = TableColumns.widths(rows, 100, 10);

		// THEN
		assertThat(widths[0], equalTo(10));
	}

	@Test
	public void GivenAllColumnsCompact_WhenWidths_ThenShareProportionallyWithLongestLine() {
		// GIVEN
		List<List<String>> rows = Arrays.asList(Arrays.asList("a", "bbb"));

		// WHEN
		int[] widths = TableColumns.widths(rows, 100, 50);

		// THEN
		// longest lines plus slack, 2 and 4, then 94 characters left shared as 1 to 3
		assertThat(widths, equalTo(new int[] { 26, 74 }));
	}

	@Test
	public void GivenTableWidthLessThanColumnsCount_WhenWidths_ThenOneCharacterPerColumn() {
		// GIVEN
		List<List<String>> rows = Arrays.asList(Arrays.asList("a", "b", "c"));

		// WHEN
		int[] widths = TableColumns.widths(rows, 1, 10);

		// THEN
		assertThat(widths, equalTo(new int[] { 1, 1, 1 }));
	}

	@Test
	public void GivenEmptyColumns_WhenWidths_ThenEqualWidths() {
		// GIVEN
		List<List<String>> rows = List.of(Arrays.asList("", ""));

		// WHEN
		int[] widths = TableColumns.widths(rows, 100, 10);

		// THEN
		assertThat(widths, equalTo(new int[] { 50, 50 }));
	}

	@Test
	public void GivenMissingCells_WhenWidths_ThenTreatAsEmpty() {
		// GIVEN
		List<List<String>> rows = Arrays.asList(Arrays.asList("Name", "Description"), Arrays.asList("a"));

		// WHEN
		int[] widths = TableColumns.widths(rows, 50, 10);

		// THEN
		assertThat(widths.length, equalTo(2));
		assertThat(Arrays.stream(widths).sum(), equalTo(50));
	}

	@Test
	public void GivenWidths_WhenPercents_ThenProportionalSummingToFullWidth() {
		// GIVEN
		double[] widths = new double[] { 1, 1, 1, 1, 1, 1, 1 };

		// WHEN
		int[] percents = TableColumns.percents(widths);
		int[] quarters = TableColumns.percents(new double[] { 1, 3 });

		// THEN
		assertThat(Arrays.stream(percents).sum(), equalTo(TableColumns.FULL_WIDTH));
		assertThat(quarters, equalTo(new int[] { 1250, 3750 }));
	}
}
