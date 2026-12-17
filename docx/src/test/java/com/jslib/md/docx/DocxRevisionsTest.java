package com.jslib.md.docx;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Element;

import com.jslib.md.docx.xml.DocxDocument;
import com.jslib.md.docx.xml.Wml;

public class DocxRevisionsTest {
	private XWPFTable table;
	private int templateRowsCount;

	@Before
	public void beforeTest() throws IOException {
		templateRowsCount = TestDocuments.reload(TestDocuments.template()).getTables().get(1).getNumberOfRows();
	}

	@Test
	public void GivenFormattedAndEmptyCells_WhenVisit_ThenCopyPlainTextPerColumn() throws IOException {
		// GIVEN
		String markdown = "|Author|Date|Description|\n|-|-|-|\n" //
				+ "|**Iulian** Rotaru|2026-11-23|Fix `DocxRevisions` for [links](https://x.org) and *emphasis*.|\n" //
				+ "|Iulian Rotaru||Empty date cell.|\n";

		// WHEN
		generate(markdown);

		// THEN
		assertThat(table.getNumberOfRows(), equalTo(templateRowsCount + 2));
		assertThat(cells(templateRowsCount), contains("Iulian Rotaru", "2026-11-23", "Fix DocxRevisions for links and emphasis."));
		assertThat(cells(templateRowsCount + 1), contains("Iulian Rotaru", "", "Empty date cell."));
	}

	@Test
	public void GivenTableWithHeaderOnly_WhenVisit_ThenAddNoRows() throws IOException {
		// GIVEN
		String markdown = "|Author|Date|Description|\n|-|-|-|\n";

		// WHEN
		generate(markdown);

		// THEN
		assertThat(table.getNumberOfRows(), equalTo(templateRowsCount));
	}

	@Test
	public void GivenTablesWithCaptions_WhenFindTable_ThenSelectRevisionsCaption() throws IOException {
		// GIVEN
		DocxDocument document = document("<w:tbl><w:tblPr><w:tblCaption w:val=\"banner\"/></w:tblPr></w:tbl>"
				+ "<w:tbl><w:tblPr><w:tblCaption w:val=\"other\"/></w:tblPr></w:tbl>"
				+ "<w:tbl><w:tblPr><w:tblCaption w:val=\" Revisions \"/></w:tblPr><w:tr><w:tc><w:p/></w:tc></w:tr></w:tbl>");

		// WHEN
		Element table = DocxRevisions.table(document);

		// THEN
		assertThat(Wml.children(table, "tr").size(), equalTo(1));
	}

	@Test
	public void GivenLegacyTemplateWithoutCaptions_WhenFindTable_ThenSelectSecondTable() throws IOException {
		// GIVEN
		DocxDocument document = document("<w:tbl/><w:tbl><w:tr/></w:tbl><w:tbl/>");

		// WHEN
		Element table = DocxRevisions.table(document);

		// THEN
		assertThat(Wml.children(table, "tr").size(), equalTo(1));
	}

	@Test
	public void GivenNoRevisionsTable_WhenVisit_ThenIgnoreRevisions() throws IOException {
		// GIVEN
		DocxDocument single = document("<w:tbl><w:tr/></w:tbl>");
		DocxDocument otherCaptions = document("<w:tbl><w:tblPr><w:tblCaption w:val=\"banner\"/></w:tblPr></w:tbl><w:tbl><w:tr/></w:tbl>");
		String markdown = "|Author|Date|Description|\n|-|-|-|\n|Iulian Rotaru|2026-12-17|Created.|\n";

		// WHEN
		TestDocuments.parse(markdown).accept(new DocxRevisions(single));
		TestDocuments.parse(markdown).accept(new DocxRevisions(otherCaptions));

		// THEN
		assertThat(DocxRevisions.table(single), nullValue());
		assertThat(DocxRevisions.table(otherCaptions), nullValue());
		assertThat(Wml.children(Wml.children(single.body(), "tbl").get(0), "tr").size(), equalTo(1));
	}

	@Test
	public void GivenBuiltInTemplate_WhenFindTable_ThenUseRevisionsCaption() throws IOException {
		// GIVEN
		DocxDocument document = TestDocuments.template();

		// WHEN
		Element table = DocxRevisions.table(document);

		// THEN
		assertThat(Wml.attr(Wml.child(Wml.child(table, "tblPr"), "tblCaption"), "val"), equalTo(DocxRevisions.CAPTION));
	}

	/** Package with given body content, before body section properties. */
	private static DocxDocument document(String content) throws IOException {
		String styles = "<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"/>";
		DocxDocument document = new DocxDocument(new ByteArrayInputStream(DocxStylesTest.packageWithoutNumbering(styles)));
		Element body = document.body();
		Element parsed = Wml.parse(new ByteArrayInputStream(("<w:body xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">" + content
				+ "</w:body>").getBytes(StandardCharsets.UTF_8))).getDocumentElement();
		Element sectPr = Wml.child(body, "sectPr");
		for (Element table : Wml.children(parsed, "tbl")) {
			body.insertBefore(body.getOwnerDocument().importNode(table, true), sectPr);
		}
		return document;
	}

	private void generate(String markdown) throws IOException {
		DocxDocument document = TestDocuments.template();
		TestDocuments.parse(markdown).accept(new DocxRevisions(document));
		table = TestDocuments.reload(document).getTables().get(1);
	}

	private List<String> cells(int rowIndex) {
		return table.getRow(rowIndex).getTableCells().stream().map(XWPFTableCell::getText).collect(Collectors.toList());
	}
}
