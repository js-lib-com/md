package com.jslib.md.man;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.ext.gfm.tables.TableCell;
import org.commonmark.ext.gfm.tables.TableHead;
import org.commonmark.node.BlockQuote;
import org.commonmark.node.BulletList;
import org.commonmark.node.Code;
import org.commonmark.node.Emphasis;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Heading;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Image;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.Link;
import org.commonmark.node.ListBlock;
import org.commonmark.node.ListItem;
import org.commonmark.node.Node;
import org.commonmark.node.OrderedList;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.StrongEmphasis;
import org.commonmark.node.Text;
import org.commonmark.node.ThematicBreak;

import com.jslib.md.CustomVisitor;
import com.jslib.md.PlainText;

/**
 * Markdown visitor writing groff man macros, see {@link ManGenerator} for supported Markdown layout.
 * <p>
 * Inline content is collected as runs of text with the same font, roman, bold or italic, then written with font macros:
 * a single font word group with <code>.B</code> or <code>.I</code> and a word group alternating two fonts with
 * <code>.BR</code>, <code>.RI</code> and the like, e.g. <code>[*options*]</code> as <code>.RI [ options ]</code>. Roman
 * text is written as plain text lines. Inline font escapes, e.g. <code>\fB</code>, are used only when no macro fits, e.g.
 * bold italic or three fonts without a space between them.
 */
class ManVisitor extends CustomVisitor {
	/** Manual title heading, e.g. <code>MDT(1) — User Commands</code>; manual name is optional. */
	private static final Pattern TITLE = Pattern.compile("(\\S+)\\((\\w+)\\)(?:\\s*[—–-]+\\s*(.*))?");
	/** Dash separating name from description in NAME section. */
	private static final Pattern NAME_DASH = Pattern.compile("\\s+[—–-]+\\s+");
	private static final Pattern SPACES = Pattern.compile("\\s+");
	/** Plain text lines are wrapped at this width, for readable groff source. */
	private static final int LINE_WIDTH = 78;

	private static final char ROMAN = 'R';
	private static final char BOLD = 'B';
	private static final char ITALIC = 'I';
	/** Bold italic, there is no macro for it so it is always written with font escape. */
	private static final char BOLD_ITALIC = 'X';

	/** Version appended to footer, null for footer as written. */
	private final String version;
	private final StringBuilder out = new StringBuilder();
	/** A block macro was just written, e.g. section heading or list item, and next paragraph does not need its own. */
	private boolean blockStart = true;
	/** Paragraph following manual title, already written as .TH footer. */
	private Paragraph footer;
	private String section = "";
	private boolean tables;
	private int bold;
	private int italic;
	/** Inline content collected since last flush, as text runs with the same font. */
	private final List<Run> runs = new ArrayList<>();
	/** Indentation of nested lists items, innermost on top. */
	private final Deque<Integer> listIndents = new ArrayDeque<>();

	ManVisitor(String version) {
		this.version = version;
	}

	/** Generated groff source; if there are tables, it starts with tbl preprocessor hint, used by man command. */
	String groff() {
		flush();
		return tables ? "'\\\" t\n" + out : out.toString();
	}

	// --------------------------------------------------------------------------------------------
	// blocks

	@Override
	public void visit(Heading heading) {
		String text = PlainText.of(heading);
		if (heading.getLevel() == 1) {
			Matcher matcher = TITLE.matcher(text);
			if (!matcher.matches()) {
				throw new IllegalArgumentException("Invalid manual title, expected NAME(SECTION) — Manual, found: " + text);
			}
			String source = "";
			if (heading.getNext() instanceof Paragraph) {
				footer = (Paragraph) heading.getNext();
				source = PlainText.of(footer);
			}
			if (version != null) {
				source = source.isEmpty() ? version : source + " " + version;
			}
			String manual = matcher.group(3) != null ? matcher.group(3) : "";
			line(".TH " + quote(escapeArgument(matcher.group(1), false)) + " " + matcher.group(2) + " \"\" " + quote(escapeArgument(source, false)) + " "
					+ quote(escapeArgument(manual, false)));
		} else {
			// heading macros join all arguments, so no quotes are needed
			section = text;
			line((heading.getLevel() == 2 ? ".SH " : ".SS ") + escapeArgument(text, false));
		}
		blockStart = true;
	}

	@Override
	public void visit(Paragraph paragraph) {
		if (paragraph == footer) {
			return;
		}
		if (section.equalsIgnoreCase("NAME")) {
			// apropos and mandb expect plain 'name \- description'
			startBlock(paragraph);
			append(NAME_DASH.matcher(PlainText.of(paragraph)).replaceFirst(" - "));
			flush();
			return;
		}

		Text description = definition(paragraph);
		if (description == null) {
			startBlock(paragraph);
			visitChildren(paragraph);
			flush();
			return;
		}

		line(".TP");
		blockStart = false;
		for (Node node = paragraph.getFirstChild(); node != description.getPrevious(); node = node.getNext()) {
			node.accept(this);
		}
		flushTag();
		append(description.getLiteral().substring(1));
		for (Node node = description.getNext(); node != null; node = node.getNext()) {
			node.accept(this);
		}
		flush();
	}

	/**
	 * Description text of a definition paragraph, that is, a term line followed by a line starting with colon, e.g.
	 * <code>**--help**\n: Show help.</code>; returns null if paragraph is not a definition.
	 */
	private static Text definition(Paragraph paragraph) {
		for (Node node = paragraph.getFirstChild(); node != null; node = node.getNext()) {
			if (node instanceof SoftLineBreak) {
				Node next = node.getNext();
				if (next instanceof Text && ((Text) next).getLiteral().startsWith(":")) {
					return (Text) next;
				}
				return null;
			}
		}
		return null;
	}

	@Override
	public void visit(FencedCodeBlock codeBlock) {
		code(codeBlock, codeBlock.getLiteral());
	}

	@Override
	public void visit(IndentedCodeBlock codeBlock) {
		code(codeBlock, codeBlock.getLiteral());
	}

	private void code(Node block, String literal) {
		startBlock(block);
		line(".RS 4");
		line(".EX");
		String content = literal.endsWith("\n") ? literal.substring(0, literal.length() - 1) : literal;
		for (String codeLine : content.split("\n", -1)) {
			// leading spaces are significant in example, so line is not wrapped
			line(controlSafe(escape(codeLine, true)));
		}
		line(".EE");
		line(".RE");
	}

	@Override
	public void visit(BulletList list) {
		list(list, -1);
	}

	@Override
	public void visit(OrderedList list) {
		list(list, list.getStartNumber());
	}

	/** Write list items as indented paragraphs; start number is negative for bullet list. */
	private void list(ListBlock list, int startNumber) {
		boolean nested = list.getParent() instanceof ListItem;
		if (nested) {
			// with no argument, inset is the enclosing item indentation
			line(".RS");
		} else {
			startBlock(list);
		}
		int indent = startNumber < 0 ? 2 : 4;
		listIndents.push(indent);
		int number = startNumber;
		for (Node item = list.getFirstChild(); item != null; item = item.getNext()) {
			String tag = startNumber < 0 ? "\\(bu" : (number++) + ".";
			line(".IP " + tag + " " + indent);
			blockStart = true;
			visitChildren(item);
		}
		listIndents.pop();
		if (nested) {
			line(".RE");
		}
		blockStart = false;
	}

	@Override
	public void visit(BlockQuote blockQuote) {
		startBlock(blockQuote);
		line(".RS 4");
		blockStart = true;
		visitChildren(blockQuote);
		line(".RE");
		blockStart = false;
	}

	/**
	 * Two columns table is written as tagged paragraphs, first column as tag and second as description, header row
	 * omitted; a wider table needs tbl preprocessor, since there are no table macros.
	 */
	@Override
	public void visit(TableBlock table) {
		List<List<TableCell>> rows = new ArrayList<>();
		int headerRows = 0;
		for (Node part = table.getFirstChild(); part != null; part = part.getNext()) {
			for (Node row = part.getFirstChild(); row != null; row = row.getNext()) {
				List<TableCell> cells = new ArrayList<>();
				for (Node cell = row.getFirstChild(); cell != null; cell = cell.getNext()) {
					cells.add((TableCell) cell);
				}
				rows.add(cells);
				if (part instanceof TableHead) {
					++headerRows;
				}
			}
		}
		if (rows.isEmpty()) {
			return;
		}
		if (rows.get(0).size() == 2) {
			taggedParagraphs(rows.subList(headerRows, rows.size()));
		} else {
			tbl(table, rows, headerRows);
		}
	}

	private void taggedParagraphs(List<List<TableCell>> rows) {
		for (List<TableCell> cells : rows) {
			line(".TP");
			visitChildren(cells.get(0));
			flushTag();
			if (cells.size() > 1) {
				visitChildren(cells.get(1));
				flush();
			}
		}
		blockStart = false;
	}

	private void tbl(TableBlock table, List<List<TableCell>> rows, int headerRows) {
		tables = true;
		startBlock(table);

		// column with longest text expands to fill line, other columns are as wide as their content
		List<TableCell> header = rows.get(0);
		int[] lengths = new int[header.size()];
		for (List<TableCell> cells : rows) {
			for (int i = 0; i < cells.size() && i < lengths.length; ++i) {
				lengths[i] += PlainText.of(cells.get(i)).length();
			}
		}
		int wide = 0;
		for (int i = 1; i < lengths.length; ++i) {
			if (lengths[i] > lengths[wide]) {
				wide = i;
			}
		}

		line(".TS");
		StringBuilder headerFormat = new StringBuilder();
		StringBuilder bodyFormat = new StringBuilder();
		for (int i = 0; i < header.size(); ++i) {
			String alignment = alignment(header.get(i));
			if (i > 0) {
				headerFormat.append(' ');
				bodyFormat.append(' ');
			}
			headerFormat.append(alignment).append('b');
			bodyFormat.append(alignment).append(i == wide ? "x" : "");
		}
		if (headerRows > 0) {
			line(headerFormat.toString());
		}
		line(bodyFormat + ".");

		for (int r = 0; r < rows.size(); ++r) {
			List<TableCell> cells = rows.get(r);
			for (int i = 0; i < cells.size(); ++i) {
				if (i > 0) {
					out.append('\t');
				}
				TableCell cell = cells.get(i);
				if (cell.getFirstChild() != null) {
					// text block allows cell content to wrap on multiple lines
					out.append("T{\n");
					visitChildren(cell);
					flush();
					out.append("T}");
				}
			}
			out.append('\n');
			if (r == headerRows - 1) {
				line("_");
			}
		}
		line(".TE");
		blockStart = false;
	}

	private static String alignment(TableCell cell) {
		if (cell.getAlignment() == null) {
			return "l";
		}
		switch (cell.getAlignment()) {
		case CENTER:
			return "c";
		case RIGHT:
			return "r";
		default:
			return "l";
		}
	}

	@Override
	public void visit(ThematicBreak thematicBreak) {
	}

	@Override
	public void visit(HtmlBlock htmlBlock) {
	}

	/** Start a block with paragraph macro, unless a block macro was just written. */
	private void startBlock(Node block) {
		if (blockStart) {
			blockStart = false;
			return;
		}
		if (block.getParent() instanceof ListItem) {
			// next paragraph of the same list item keeps item indentation
			line(".IP \"\" " + listIndents.peek());
		} else {
			line(".PP");
		}
	}

	// --------------------------------------------------------------------------------------------
	// inlines, collected as font runs

	@Override
	public void visit(HtmlInline htmlInline) {
	}

	@Override
	public void visit(Text text) {
		append(text.getLiteral());
	}

	@Override
	public void visit(Code code) {
		append(code.getLiteral());
	}

	@Override
	public void visit(StrongEmphasis strongEmphasis) {
		++bold;
		visitChildren(strongEmphasis);
		--bold;
	}

	@Override
	public void visit(Emphasis emphasis) {
		++italic;
		visitChildren(emphasis);
		--italic;
	}

	/** Source line breaks are not kept, text lines are wrapped again. */
	@Override
	public void visit(SoftLineBreak softLineBreak) {
		append(" ");
	}

	@Override
	public void visit(HardLineBreak hardLineBreak) {
		flush();
		line(".br");
	}

	@Override
	public void visit(Link link) {
		visitChildren(link);
		String text = PlainText.of(link);
		String destination = link.getDestination();
		if (!destination.equals(text) && !destination.equals("mailto:" + text)) {
			append(" <" + destination + ">");
		}
	}

	@Override
	public void visit(Image image) {
		append(PlainText.of(image));
	}

	private void append(String text) {
		char font = bold > 0 ? (italic > 0 ? BOLD_ITALIC : BOLD) : (italic > 0 ? ITALIC : ROMAN);
		if (!runs.isEmpty() && runs.get(runs.size() - 1).font == font) {
			runs.get(runs.size() - 1).text.append(text);
		} else {
			runs.add(new Run(font, text));
		}
	}

	/**
	 * Write collected inline content as filled text: word groups separated by roman spaces, written on their own line
	 * with font macro; consecutive roman words are written as plain text lines.
	 */
	private void flush() {
		List<String> words = new ArrayList<>();
		for (List<Run> group : groups(runs)) {
			if (group.size() == 1 && group.get(0).font == ROMAN) {
				words.add(escape(group.get(0).text.toString(), false));
				continue;
			}
			text(words);
			line(fontLine(group));
		}
		text(words);
		runs.clear();
	}

	/** Write collected inline content as a single line, as required by tagged paragraph tag. */
	private void flushTag() {
		List<Run> tag = trim(runs);
		if (!tag.isEmpty()) {
			line(tag.size() == 1 && tag.get(0).font == ROMAN ? controlSafe(escape(tag.get(0).text.toString(), false)) : fontLine(tag));
		}
		runs.clear();
	}

	/** Split runs into word groups, at roman white spaces; a group has no roman spaces, but bold or italic text may. */
	private static List<List<Run>> groups(List<Run> runs) {
		List<List<Run>> groups = new ArrayList<>();
		List<Run> group = new ArrayList<>();
		for (Run run : runs) {
			String text = run.text.toString();
			if (run.font != ROMAN) {
				add(group, run.font, text.strip());
				continue;
			}
			int start = 0;
			Matcher spaces = SPACES.matcher(text);
			while (spaces.find()) {
				add(group, ROMAN, text.substring(start, spaces.start()));
				if (!group.isEmpty()) {
					groups.add(group);
					group = new ArrayList<>();
				}
				start = spaces.end();
			}
			add(group, ROMAN, text.substring(start));
		}
		if (!group.isEmpty()) {
			groups.add(group);
		}
		return groups;
	}

	/** Runs with leading and trailing white spaces removed and adjacent runs with the same font merged. */
	private static List<Run> trim(List<Run> runs) {
		List<Run> trimmed = new ArrayList<>();
		for (Run run : runs) {
			add(trimmed, run.font, run.text.toString());
		}
		if (!trimmed.isEmpty()) {
			Run first = trimmed.get(0);
			first.text.replace(0, first.text.length(), first.text.toString().stripLeading());
			Run last = trimmed.get(trimmed.size() - 1);
			last.text.replace(0, last.text.length(), last.text.toString().stripTrailing());
			trimmed.removeIf(run -> run.text.length() == 0);
		}
		return trimmed;
	}

	private static void add(List<Run> group, char font, String text) {
		if (text.isEmpty()) {
			return;
		}
		if (!group.isEmpty() && group.get(group.size() - 1).font == font) {
			group.get(group.size() - 1).text.append(text);
		} else {
			group.add(new Run(font, text));
		}
	}

	/**
	 * Line for a word group: single font macro, e.g. <code>.B mdt</code>, alternating fonts macro, e.g.
	 * <code>.BR \-h ", " \-\-help</code>, with a third font embedded in roman arguments, if any, e.g.
	 * <code>.BR \-\-language " \fIlang\fR[,\fIlang\fR...]"</code>, or, if no macro fits, text with font escapes.
	 */
	private static String fontLine(List<Run> group) {
		char first = group.get(0).font;
		if (group.size() == 1 && first != BOLD_ITALIC) {
			// single font macros join all arguments, so no quotes are needed
			String text = group.get(0).text.toString();
			return first == ROMAN ? controlSafe(escape(text, false)) : "." + first + " " + escapeArgument(text, literal(first));
		}

		char second = group.size() > 1 ? group.get(1).font : first;
		boolean alternating = group.size() > 1 && first != BOLD_ITALIC && second != BOLD_ITALIC;
		for (int i = 0; i < group.size() && alternating; ++i) {
			alternating = group.get(i).font == (i % 2 == 0 ? first : second);
		}
		if (alternating) {
			StringBuilder line = new StringBuilder().append('.').append(first).append(second);
			for (Run run : group) {
				line.append(' ').append(quote(escapeArgument(run.text.toString(), literal(run.font))));
			}
			return line.toString();
		}

		char macroFont = first != ROMAN ? first : second;
		if (macroFont != BOLD_ITALIC) {
			// macro font runs are arguments of their own, other runs are merged into roman arguments between them
			StringBuilder line = new StringBuilder().append('.');
			line.append(first == macroFont ? "" + macroFont + ROMAN : "" + ROMAN + macroFont);
			StringBuilder roman = null;
			for (Run run : group) {
				String text = run.text.toString();
				if (run.font == macroFont) {
					if (roman != null) {
						line.append(' ').append(quote(roman.toString()));
						roman = null;
					}
					line.append(' ').append(quote(escapeArgument(text, literal(macroFont))));
					continue;
				}
				if (roman == null) {
					roman = new StringBuilder();
				}
				if (run.font == ROMAN) {
					roman.append(escapeArgument(text, false));
				} else {
					roman.append(fontEscape(run.font)).append(escapeArgument(text, literal(run.font))).append("\\fR");
				}
			}
			if (roman != null) {
				line.append(' ').append(quote(roman.toString()));
			}
			return line.toString();
		}

		StringBuilder line = new StringBuilder();
		char font = ROMAN;
		for (Run run : group) {
			if (run.font != font) {
				line.append(fontEscape(run.font));
				font = run.font;
			}
			line.append(escape(run.text.toString(), literal(run.font)));
		}
		if (font != ROMAN) {
			line.append("\\fR");
		}
		return controlSafe(line.toString());
	}

	/** Bold text is literal, e.g. options and commands; italic text is a placeholder, e.g. working-dir. */
	private static boolean literal(char font) {
		return font == BOLD || font == BOLD_ITALIC;
	}

	private static String fontEscape(char font) {
		return font == BOLD_ITALIC ? "\\f(BI" : "\\f" + font;
	}

	/** Write plain text words as lines wrapped at line width, then clear words. */
	private void text(List<String> words) {
		StringBuilder line = new StringBuilder();
		for (String word : words) {
			if (line.length() > 0 && line.length() + 1 + word.length() > LINE_WIDTH) {
				line(controlSafe(line.toString()));
				line.setLength(0);
			}
			if (line.length() > 0) {
				line.append(' ');
			}
			line.append(word);
		}
		if (line.length() > 0) {
			line(controlSafe(line.toString()));
		}
		words.clear();
	}

	// --------------------------------------------------------------------------------------------
	// groff source

	private void line(String line) {
		out.append(line).append('\n');
	}

	/** Text line starting with a control character would be taken for a request, so it is guarded by zero width. */
	private static String controlSafe(String line) {
		return line.startsWith(".") || line.startsWith("'") ? "\\&" + line : line;
	}

	/**
	 * Escape backslashes and dashes. In literal text, e.g. bold options and commands, all dashes are minus signs, so that
	 * copied text works; otherwise a dash between letters or digits is a hyphen, e.g. user-guide. Non-ASCII characters
	 * are written as Unicode escapes, e.g. <code>\[u2014]</code> for em dash, so that groff source is plain ASCII and is
	 * rendered the same with or without <b>preconv</b> preprocessor.
	 */
	private static String escape(String text, boolean literal) {
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < text.length(); ++i) {
			char c = text.charAt(i);
			if (c > 0x7F) {
				int codePoint = text.codePointAt(i);
				builder.append(String.format("\\[u%04X]", codePoint));
				i += Character.charCount(codePoint) - 1;
				continue;
			}
			switch (c) {
			case '\\':
				builder.append("\\e");
				break;
			case '-':
				boolean hyphen = !literal && i > 0 && i < text.length() - 1 && Character.isLetterOrDigit(text.charAt(i - 1))
						&& Character.isLetterOrDigit(text.charAt(i + 1));
				builder.append(hyphen ? "-" : "\\-");
				break;
			default:
				builder.append(c);
			}
		}
		return builder.toString();
	}

	/** Escaped macro argument, with double quotes escaped too since they delimit arguments. */
	private static String escapeArgument(String text, boolean literal) {
		return escape(text, literal).replace("\"", "\\(dq");
	}

	/** Macro argument from escaped text, quoted only if empty or with spaces. */
	private static String quote(String escaped) {
		return escaped.isEmpty() || escaped.contains(" ") ? "\"" + escaped + "\"" : escaped;
	}

	/** Text with the same font. */
	private static final class Run {
		final char font;
		final StringBuilder text;

		Run(char font, String text) {
			this.font = font;
			this.text = new StringBuilder(text);
		}
	}
}
