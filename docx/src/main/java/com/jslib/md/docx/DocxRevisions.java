package com.jslib.md.docx;

import java.util.ArrayList;
import java.util.List;

import org.commonmark.ext.gfm.tables.TableCell;
import org.commonmark.ext.gfm.tables.TableHead;
import org.commonmark.ext.gfm.tables.TableRow;
import org.commonmark.node.Node;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;

import com.jslib.md.CustomVisitor;
import com.jslib.md.PlainText;
import com.jslib.md.docx.xml.DocxDocument;
import com.jslib.md.docx.xml.Wml;

/**
 * Copy revisions Markdown table body rows into document template revisions table. Cell content is copied as plain text,
 * whatever inline formatting it has. Revisions table is the template body table with <code>revisions</code> caption,
 * i.e. Word table Alt Text title, case insensitive; for templates without caption, the second body table, as in
 * templates derived from the built-in one. A template without revisions table is valid: revisions are ignored.
 */
public class DocxRevisions extends CustomVisitor {
	private static final Logger log = LoggerFactory.getLogger(DocxRevisions.class);
	/** Caption, i.e. Alt Text title, that marks template revisions table. */
	public static final String CAPTION = "revisions";

	private final Element table;
	private final int columnsCount;

	public DocxRevisions(DocxDocument document) {
		this.table = table(document);
		if (table == null) {
			log.warn("DOCX template has no revisions table, i.e. a table with Alt Text title '{}'; revisions are ignored.", CAPTION);
		}
		// new rows have the same cells count as the first table row
		List<Element> rows = table == null ? List.of() : Wml.children(table, "tr");
		this.columnsCount = rows.isEmpty() ? 0 : Wml.children(rows.get(0), "tc").size();
	}

	/** Template revisions table or null if template has none. */
	static Element table(DocxDocument document) {
		List<Element> tables = Wml.children(document.body(), "tbl");
		boolean captions = false;
		for (Element table : tables) {
			Element properties = Wml.child(table, "tblPr");
			Element caption = properties != null ? Wml.child(properties, "tblCaption") : null;
			if (caption != null) {
				if (Wml.attr(caption, "val").strip().equalsIgnoreCase(CAPTION)) {
					return table;
				}
				captions = true;
			}
		}
		// legacy templates mark revisions table by position; tables with other captions mean template uses captions
		return !captions && tables.size() >= 2 ? tables.get(1) : null;
	}

	@Override
	public void visit(TableHead head) {
		// header row is already present in template revisions table
	}

	@Override
	public void visit(TableRow mdRow) {
		if (table == null) {
			return;
		}

		List<String> cellTexts = new ArrayList<>();
		for (Node cell = mdRow.getFirstChild(); cell != null; cell = cell.getNext()) {
			if (cell instanceof TableCell) {
				cellTexts.add(PlainText.of(cell));
			}
		}

		if (cellTexts.size() != columnsCount) {
			log.warn("Revisions row has {} cells but revisions table has {} columns: {}", cellTexts.size(), columnsCount, cellTexts);
		}
		Element row = Wml.add(table, "tr");
		for (int i = 0; i < columnsCount; ++i) {
			Element paragraph = Wml.add(Wml.add(row, "tc"), "p");
			if (i < cellTexts.size() && !cellTexts.get(i).isEmpty()) {
				Wml.setText(Wml.add(paragraph, "r"), cellTexts.get(i));
			}
		}
	}
}
