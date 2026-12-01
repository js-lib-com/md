package com.jslib.md;

import java.util.List;

/**
 * Table columns width computed so that table height is minimal. Text is word wrapped to column width, in characters, and
 * row height is the lines count of its tallest cell. All columns start from minimal width, raised to their longest word
 * if table width allows, and remaining table width is handed out, a few characters at a time, to the column that reduces
 * table height most per character. In effect, wide columns go to cells that would otherwise wrap into tall, narrow
 * blocks, including long words that would be broken. Once no column can reduce table height, that is, every cell fits
 * on its own lines, the width left is shared proportionally with columns longest line.
 * <p>
 * A compact column, whose longest line is shorter than minimal width, e.g. an index column, takes only its longest line
 * plus a small slack, see {@link #slack(int)}, and gets nothing from the width left, so that it has no unused space.
 * <p>
 * Column width in characters is approximate for proportional fonts but good enough to compare columns.
 */
public final class TableColumns {
	/** Full width, 100%, in fiftieths of a percent. */
	public static final int FULL_WIDTH = 5000;

	private TableColumns() {
	}

	/**
	 * Compute columns width, in characters, for table text given as rows of cell texts. Missing cells are considered
	 * empty; line breaks inside cell text are preserved.
	 *
	 * @param rows table cell texts, header row included,
	 * @param tableWidth table text width, in characters; raised to columns count if smaller,
	 * @param minPercent minimal column width, in percent of table width; if too large for columns count it is reduced
	 *        to equal widths.
	 * @return columns width in characters, summing to table width.
	 */
	public static int[] widths(List<List<String>> rows, int tableWidth, int minPercent) {
		int count = rows.stream().mapToInt(List::size).max().orElse(0);
		if (count == 0) {
			return new int[0];
		}
		int width = Math.max(tableWidth, count);
		int minWidth = Math.max(1, Math.min(width * Math.max(minPercent, 0) / 100, width / count));

		Column[] columns = new Column[count];
		for (int column = 0; column < count; ++column) {
			columns[column] = new Column(rows, column, minWidth);
		}

		// columns not narrower than their longest word, if table width allows it, so that words are not broken
		int floors = 0;
		int minWidths = 0;
		for (Column column : columns) {
			floors += Math.max(column.longestWord, column.minWidth);
			minWidths += column.minWidth;
		}
		for (Column column : columns) {
			int floor = Math.max(column.longestWord, column.minWidth);
			if (floors > width) {
				// scale down extra width above minimal one so that all floors fit table width
				floor = column.minWidth + (int) ((long) (floor - column.minWidth) * (width - minWidths) / (floors - minWidths));
			}
			column.width = floor;
		}

		int remaining = width;
		for (Column column : columns) {
			remaining -= column.width;
		}
		while (remaining > 0) {
			// height of every row ignoring one column, to evaluate that column width changes
			int[][] othersHeight = othersHeight(columns, rows.size());

			int bestColumn = -1;
			int bestIncrement = 0;
			double bestGain = 0;
			for (int column = 0; column < count; ++column) {
				Column candidate = columns[column];
				int current = height(candidate.heights(candidate.width), othersHeight[column]);
				// smallest increment reducing table height; wrapping makes height a step function of width
				for (int increment = 1; increment <= remaining && candidate.width + increment <= candidate.maxWidth; ++increment) {
					int gain = current - height(candidate.heights(candidate.width + increment), othersHeight[column]);
					if (gain > 0) {
						if ((double) gain / increment > bestGain) {
							bestGain = (double) gain / increment;
							bestColumn = column;
							bestIncrement = increment;
						}
						break;
					}
				}
			}
			if (bestColumn == -1) {
				break;
			}
			columns[bestColumn].width += bestIncrement;
			remaining -= bestIncrement;
		}

		int[] widths = new int[count];
		double[] weights = new double[count];
		boolean allCompact = true;
		for (Column column : columns) {
			allCompact &= column.compact(minWidth);
		}
		for (int column = 0; column < count; ++column) {
			widths[column] = columns[column].width;
			// compact columns already fit their text with no unused space; keep them so unless all columns are compact
			weights[column] = allCompact || !columns[column].compact(minWidth) ? columns[column].longestLine : 0;
		}
		share(widths, weights, remaining);
		return widths;
	}

	/**
	 * Convert widths, in any unit, to fiftieths of a percent, rounding error going to the widest column so that sum is
	 * exactly {@link #FULL_WIDTH}.
	 */
	public static int[] percents(double[] widths) {
		int count = widths.length;
		int[] percents = new int[count];
		double total = 0;
		for (double width : widths) {
			total += width;
		}
		if (count == 0 || total <= 0) {
			share(percents, new double[count], FULL_WIDTH);
			return percents;
		}
		int sum = 0;
		int widest = 0;
		for (int i = 0; i < count; ++i) {
			percents[i] = (int) Math.round(widths[i] * FULL_WIDTH / total);
			sum += percents[i];
			if (percents[i] > percents[widest]) {
				widest = i;
			}
		}
		percents[widest] += FULL_WIDTH - sum;
		return percents;
	}

	/**
	 * Extra characters for compact columns, so that text measured as fitting does not wrap because actual glyphs are wider
	 * than average, e.g. bold header or digits: one character plus one for every ten characters of text.
	 */
	static int slack(int length) {
		return 1 + length / 10;
	}

	/** Add amount to widths, proportionally with weights, or evenly if all weights are zero; sum is preserved exactly. */
	private static void share(int[] widths, double[] weights, int amount) {
		if (widths.length == 0 || amount <= 0) {
			return;
		}
		double total = 0;
		for (double weight : weights) {
			total += weight;
		}
		int given = 0;
		double cumulated = 0;
		for (int i = 0; i < widths.length; ++i) {
			cumulated += total > 0 ? weights[i] : 1;
			// cumulative rounding so that every column gets its share and the sum is exact
			int target = (int) Math.round(amount * cumulated / (total > 0 ? total : widths.length));
			widths[i] += target - given;
			given = target;
		}
	}

	private static int[][] othersHeight(Column[] columns, int rowsCount) {
		int[][] othersHeight = new int[columns.length][rowsCount];
		for (int column = 0; column < columns.length; ++column) {
			int[] heights = columns[column].heights(columns[column].width);
			for (int other = 0; other < columns.length; ++other) {
				if (other == column) {
					continue;
				}
				for (int row = 0; row < rowsCount; ++row) {
					othersHeight[other][row] = Math.max(othersHeight[other][row], heights[row]);
				}
			}
		}
		return othersHeight;
	}

	/** Table height, in lines, given column cells height and height of the other columns, per row. */
	private static int height(int[] columnHeights, int[] othersHeight) {
		int height = 0;
		for (int row = 0; row < columnHeights.length; ++row) {
			height += Math.max(columnHeights[row], othersHeight[row]);
		}
		return height;
	}

	/** Lines count of text word wrapped to given width; empty text takes one line. */
	static int lines(String text, int width) {
		int lines = 0;
		for (String line : text.split("\n", -1)) {
			lines += wrappedLines(line.strip(), width);
		}
		return Math.max(lines, 1);
	}

	/** Greedy word wrap of a single line; words longer than width are broken. */
	private static int wrappedLines(String line, int width) {
		int lines = 1;
		int current = 0;
		for (String word : line.split("\\s+")) {
			int length = word.length();
			if (length == 0) {
				continue;
			}
			if (current > 0 && current + 1 + length <= width) {
				current += 1 + length;
				continue;
			}
			if (current > 0) {
				++lines;
			}
			// long word takes full lines and leaves its tail on the last one
			lines += (length - 1) / width;
			current = length - (length - 1) / width * width;
		}
		return lines;
	}

	/** Column cell texts and cells height, in lines, cached by column width. */
	private static final class Column {
		private final String[] texts;
		/** Width beyond which no cell wraps, that is, longest line; at least one character. */
		final int maxWidth;
		/** Minimal width for this column: table minimal width, or longest line plus slack if shorter. */
		final int minWidth;
		/** Longest line length, that is, column natural width. */
		final int longestLine;
		/** Longest word length, that is, width under which words are broken. */
		final int longestWord;
		private final int[][] heights;
		int width;

		Column(List<List<String>> rows, int column, int minWidth) {
			texts = new String[rows.size()];
			int longest = 0;
			int word = 0;
			for (int row = 0; row < rows.size(); ++row) {
				List<String> cells = rows.get(row);
				texts[row] = column < cells.size() ? cells.get(column).strip() : "";
				for (String line : texts[row].split("\n")) {
					longest = Math.max(longest, line.strip().length());
				}
				for (String token : texts[row].split("\\s+")) {
					word = Math.max(word, token.length());
				}
			}
			longestWord = word;
			longestLine = longest;
			maxWidth = Math.max(longest, 1);
			this.minWidth = longest < minWidth ? Math.min(minWidth, longest + slack(longest)) : minWidth;
			heights = new int[maxWidth + 1][];
			width = this.minWidth;
		}

		/** Column whose text fits in less than table minimal width. */
		boolean compact(int tableMinWidth) {
			return maxWidth < tableMinWidth;
		}

		int[] heights(int width) {
			int index = Math.min(width, maxWidth);
			if (heights[index] == null) {
				int[] lines = new int[texts.length];
				for (int row = 0; row < texts.length; ++row) {
					lines[row] = lines(texts[row], index);
				}
				heights[index] = lines;
			}
			return heights[index];
		}
	}
}
