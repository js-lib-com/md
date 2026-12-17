package com.jslib.md.docx;

import java.util.ArrayList;
import java.util.List;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import com.jslib.md.ProjectProperties;
import com.jslib.md.TableColumns;
import com.jslib.md.docx.xml.Wml;

/** WordprocessingML tables: table properties and columns width. */
final class DocxTables {
	private DocxTables() {
	}

	/**
	 * Create detached table element, with table style, filling page content width.
	 *
	 * @param context node from document the table belongs to,
	 * @param contentWidth page content width, in twips.
	 * @param styleId table style ID.
	 */
	static Element create(Element context, int contentWidth, String styleId) {
		Element table = Wml.create(context, "tbl");
		Element tblPr = Wml.property(table, "tblPr");
		Wml.property(tblPr, "tblStyle", styleId);
		Element width = Wml.property(tblPr, "tblW");
		Wml.attr(width, "w", contentWidth);
		Wml.attr(width, "type", "dxa");
		Wml.property(tblPr, "tblLook", "04A0");
		return table;
	}

	/**
	 * Set columns width once table rows are complete. With auto-fit enabled by project properties, columns width is
	 * computed for minimal table height; otherwise all but last column fit their content without
	 * wrapping and last column takes remaining page width.
	 */
	static void setColumnsWidth(Element table, int contentWidth, int charWidth, ProjectProperties projectProperties) {
		List<Element> rows = Wml.children(table, "tr");
		if (rows.isEmpty()) {
			return;
		}
		int columnsCount = Wml.children(rows.get(0), "tc").size();
		if (projectProperties.tableAutoFit) {
			autoFit(table, columnsCount, contentWidth, charWidth, projectProperties);
			return;
		}
		for (Element row : rows) {
			List<Element> cells = Wml.children(row, "tc");
			for (int column = 0; column < Math.min(columnsCount - 1, cells.size()); ++column) {
				Wml.property(Wml.property(cells.get(column), "tcPr"), "noWrap");
			}
		}
	}

	/** Cell left and right margins, in twips, from table style. */
	private static final int CELL_MARGINS = 2 * 108;
	/** Default font size, in half-points, if neither template default paragraph style nor document defaults set it. */
	private static final int DEFAULT_FONT_SIZE = 22;

	/**
	 * Average character width, in twips, for table text: half of font size from template default paragraph style or
	 * document defaults. Font size is in half-points and a point has 20 twips.
	 */
	static int charWidth(Document styles) {
		int fontSize = DEFAULT_FONT_SIZE;
		Element docDefaults = Wml.child(styles.getDocumentElement(), "docDefaults");
		Integer size = fontSize(docDefaults != null ? Wml.child(docDefaults, "rPrDefault") : null);
		if (size != null) {
			fontSize = size;
		}
		for (Element style : Wml.children(styles.getDocumentElement(), "style")) {
			if ("paragraph".equals(Wml.attr(style, "type")) && "1".equals(Wml.attr(style, "default"))) {
				size = fontSize(style);
				if (size != null) {
					fontSize = size;
				}
			}
		}
		return Math.max(fontSize * 10 / 2, 1);
	}

	private static Integer fontSize(Element parent) {
		Element rPr = parent != null ? Wml.child(parent, "rPr") : null;
		Element sz = rPr != null ? Wml.child(rPr, "sz") : null;
		if (sz == null) {
			return null;
		}
		try {
			return Integer.valueOf(Wml.attr(sz, "val"));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/**
	 * Set columns width, in percent, so that table height is minimal, see {@link TableColumns}. Table text width, in
	 * characters, is page content width without cell margins divided by average character width. Table layout is fixed
	 * so that word processors use computed widths.
	 */
	private static void autoFit(Element table, int columnsCount, int contentWidth, int charWidth, ProjectProperties projectProperties) {
		List<List<String>> texts = new ArrayList<>();
		for (Element row : Wml.children(table, "tr")) {
			List<String> rowTexts = new ArrayList<>();
			for (Element cell : Wml.children(row, "tc")) {
				rowTexts.add(Wml.text(cell));
			}
			texts.add(rowTexts);
		}
		int textWidth = Math.max(contentWidth - columnsCount * CELL_MARGINS, 0) / charWidth;
		int[] characters = TableColumns.widths(texts, textWidth, projectProperties.tableColumnMinWidth);
		double[] twips = new double[characters.length];
		for (int column = 0; column < characters.length; ++column) {
			twips[column] = CELL_MARGINS + (double) characters[column] * charWidth;
		}
		int[] widths = TableColumns.percents(twips);

		Element tblPr = Wml.property(table, "tblPr");
		Wml.attr(Wml.property(tblPr, "tblLayout"), "type", "fixed");

		// fixed layout uses table grid, in twips, computed from page content width
		Element grid = Wml.property(table, "tblGrid");
		while (grid.getFirstChild() != null) {
			grid.removeChild(grid.getFirstChild());
		}
		for (int width : widths) {
			Wml.attr(Wml.add(grid, "gridCol"), "w", (long) contentWidth * width / TableColumns.FULL_WIDTH);
		}

		// cell widths are in fiftieths of a percent
		for (Element row : Wml.children(table, "tr")) {
			List<Element> cells = Wml.children(row, "tc");
			for (int column = 0; column < Math.min(columnsCount, cells.size()); ++column) {
				Element tcW = Wml.property(Wml.property(cells.get(column), "tcPr"), "tcW");
				Wml.attr(tcW, "w", widths[column]);
				Wml.attr(tcW, "type", "pct");
			}
		}
	}
}
