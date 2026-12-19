package com.jslib.md.docx;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.Test;

import com.jslib.md.ProjectProperties;
import com.jslib.md.docx.xml.DocxDocument;

/**
 * Template authored with localized Word, e.g. Romanian, has localized style IDs, built-in style names in English and no
 * numbering part if it has no lists.
 */
public class DocxStylesTest {
	private static final String W = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"";

	private static final String LOCALIZED_STYLES = "<w:styles " + W + ">" //
			+ "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style>" //
			+ "<w:style w:type=\"paragraph\" w:styleId=\"Titlu1\"><w:name w:val=\"heading 1\"/></w:style>" //
			+ "<w:style w:type=\"paragraph\" w:styleId=\"Titlu2\"><w:name w:val=\"heading 2\"/></w:style>" //
			+ "<w:style w:type=\"paragraph\" w:styleId=\"Listparagraf\"><w:name w:val=\"List Paragraph\"/></w:style>" //
			+ "<w:style w:type=\"paragraph\" w:styleId=\"Citat\"><w:name w:val=\"Quote\"/><w:link w:val=\"CitatCaracter\"/></w:style>" //
			+ "<w:style w:type=\"character\" w:customStyle=\"1\" w:styleId=\"CitatCaracter\"><w:name w:val=\"Citat Caracter\"/><w:link w:val=\"Citat\"/></w:style>" //
			+ "<w:style w:type=\"paragraph\" w:styleId=\"Citatintens\"><w:name w:val=\"Intense Quote\"/></w:style>" //
			+ "</w:styles>";

	@Test
	public void GivenLocalizedStyleIds_WhenInstall_ThenResolveByBuiltInName() throws IOException {
		// GIVEN
		DocxDocument document = new DocxDocument(new ByteArrayInputStream(packageWithoutNumbering(LOCALIZED_STYLES)));

		// WHEN
		DocxStyles styles = DocxStyles.install(document);

		// THEN
		assertThat(styles.heading(1), equalTo("Titlu1"));
		assertThat(styles.heading(2), equalTo("Titlu2"));
		assertThat(styles.id(DocxStyles.LIST_PARAGRAPH), equalTo("Listparagraf"));
		assertThat(styles.id(DocxStyles.QUOTE), equalTo("Citat"));
		assertThat(styles.id(DocxStyles.QUOTE_CHAR), equalTo("CitatCaracter"));
		assertThat(styles.id(DocxStyles.INTENSE_QUOTE), equalTo("Citatintens"));
		// styles missing from template are added with canonical IDs
		assertThat(styles.heading(3), equalTo("Heading3"));
		assertThat(styles.id(DocxStyles.NO_SPACING), equalTo("NoSpacing"));
		assertThat(styles.id(DocxStyles.HYPERLINK), equalTo("Hyperlink"));
	}

	@Test
	public void GivenTemplateWithoutStylesAndNumbering_WhenGenerate_ThenAddStylesAndNumbering() throws IOException {
		// GIVEN
		String styles = "<w:styles " + W + "><w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style></w:styles>";
		DocxDocument document = new DocxDocument(new ByteArrayInputStream(packageWithoutNumbering(styles)));

		// WHEN
		TestDocuments.parse("# Title\n\n- item\n\n> quote [link](https://example.com)\n\n    code\n\n##### H5\n###### H6")
				.accept(new DocxVisitor(document, new ProjectProperties(properties("link.enabled", "true"))));

		// THEN
		XWPFDocument reloaded = TestDocuments.reload(document);
		assertThat(reloaded.getNumbering(), notNullValue());
		for (String styleId : new String[] { "Heading1", "Heading5", "Heading6", "ListParagraph", "NoSpacing", "Hyperlink", "IntenseQuote", "IntenseQuoteChar",
				"Quote", "QuoteChar" }) {
			assertThat(styleId, reloaded.getStyles().styleExist(styleId), equalTo(true));
		}
		assertThat(reloaded.getParagraphs().get(1).getNumID(), notNullValue());
	}

	@Test
	public void GivenLocalizedTemplate_WhenGenerate_ThenUseTemplateStyleIds() throws IOException {
		// GIVEN
		DocxDocument document = new DocxDocument(new ByteArrayInputStream(packageWithoutNumbering(LOCALIZED_STYLES)));

		// WHEN
		TestDocuments.parse("# Title\n## Subtitle\n\n- item\n\n> quoted `code`\n").accept(new DocxVisitor(document, ProjectProperties.empty()));

		// THEN
		XWPFDocument reloaded = TestDocuments.reload(document);
		List<XWPFParagraph> paragraphs = reloaded.getParagraphs();
		assertThat(paragraphs.stream().map(XWPFParagraph::getStyle).collect(Collectors.toList()), contains("Titlu1", "Titlu2", "Listparagraf", "Citatintens"));
		assertThat(paragraphs.get(3).getRuns().get(1).getStyle(), equalTo("CitatCaracter"));
		assertThat(reloaded.getStyles().styleExist("Heading1"), equalTo(false));
		assertThat(reloaded.getStyles().styleExist("ListParagraph"), equalTo(false));
	}

	private static java.util.Properties properties(String name, String value) {
		java.util.Properties properties = new java.util.Properties();
		properties.setProperty(name, value);
		return properties;
	}

	/** Minimal DOCX package, as saved by Word from a blank document: no numbering part. */
	static byte[] packageWithoutNumbering(String styles) throws IOException {
		Map<String, String> parts = Map.of( //
				"[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" //
						+ "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" //
						+ "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" //
						+ "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" //
						+ "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>" //
						+ "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>" //
						+ "</Types>", //
				"_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" //
						+ "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" //
						+ "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>" //
						+ "</Relationships>", //
				"word/_rels/document.xml.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" //
						+ "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" //
						+ "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>" //
						+ "</Relationships>", //
				"word/document.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" //
						+ "<w:document " + W + "><w:body><w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/>" //
						+ "<w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\" w:header=\"708\" w:footer=\"708\" w:gutter=\"0\"/></w:sectPr></w:body></w:document>", //
				"word/styles.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" + styles);
		ByteArrayOutputStream buffer = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(buffer)) {
			for (Map.Entry<String, String> part : parts.entrySet()) {
				zip.putNextEntry(new ZipEntry(part.getKey()));
				zip.write(part.getValue().getBytes(UTF_8));
				zip.closeEntry();
			}
		}
		return buffer.toByteArray();
	}

	@Test
	public void GivenHeading1PageBreakBefore_WhenInstall_ThenHeadingPageBreak() throws IOException {
		// direct property
		assertThat(headingPageBreak("<w:style w:type=\"paragraph\" w:styleId=\"Titlu1\"><w:name w:val=\"heading 1\"/>"
				+ "<w:pPr><w:pageBreakBefore/></w:pPr></w:style>"), equalTo(true));
		// inherited from base style
		assertThat(headingPageBreak("<w:style w:type=\"paragraph\" w:styleId=\"Chapter\"><w:name w:val=\"Chapter\"/>"
				+ "<w:pPr><w:pageBreakBefore w:val=\"true\"/></w:pPr></w:style>"
				+ "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/><w:basedOn w:val=\"Chapter\"/></w:style>"), equalTo(true));
		// disabled, overriding base style
		assertThat(headingPageBreak("<w:style w:type=\"paragraph\" w:styleId=\"Chapter\"><w:name w:val=\"Chapter\"/>"
				+ "<w:pPr><w:pageBreakBefore/></w:pPr></w:style>"
				+ "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/><w:basedOn w:val=\"Chapter\"/>"
				+ "<w:pPr><w:pageBreakBefore w:val=\"0\"/></w:pPr></w:style>"), equalTo(false));
		// template heading 1 without property
		assertThat(headingPageBreak("<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/></w:style>"), equalTo(false));
		// heading 1 missing from template is added from resources, with page break
		assertThat(headingPageBreak(""), equalTo(true));
	}

	@Test
	public void GivenHeading1NumberingOff_WhenInstall_ThenNoHeadingNumbers() throws IOException {
		// direct property
		assertThat(headingNumbers("<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/>"
				+ "<w:pPr><w:numPr><w:numId w:val=\"0\"/></w:numPr></w:pPr></w:style>"), equalTo(false));
		// inherited from base style
		assertThat(headingNumbers("<w:style w:type=\"paragraph\" w:styleId=\"Section\"><w:name w:val=\"Section\"/>"
				+ "<w:pPr><w:numPr><w:numId w:val=\"0\"/></w:numPr></w:pPr></w:style>"
				+ "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/><w:basedOn w:val=\"Section\"/></w:style>"), equalTo(false));
		// numbered by template list, not explicitly off
		assertThat(headingNumbers("<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/>"
				+ "<w:pPr><w:numPr><w:numId w:val=\"3\"/></w:numPr></w:pPr></w:style>"), equalTo(true));
		// template heading 1 without property and heading 1 missing from template
		assertThat(headingNumbers("<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/></w:style>"), equalTo(true));
		assertThat(headingNumbers(""), equalTo(true));
	}

	private static boolean headingNumbers(String styles) throws IOException {
		String xml = "<w:styles " + W + "><w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style>"
				+ styles + "</w:styles>";
		return DocxStyles.install(new DocxDocument(new ByteArrayInputStream(packageWithoutNumbering(xml)))).headingNumbers();
	}

	@Test
	public void GivenHeading1NumberingOff_WhenGenerate_ThenHeadingsWithoutNumbers() throws IOException {
		// GIVEN
		String styles = "<w:styles " + W + "><w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style>"
				+ "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/>"
				+ "<w:pPr><w:numPr><w:numId w:val=\"0\"/></w:numPr></w:pPr></w:style></w:styles>";
		DocxDocument document = new DocxDocument(new ByteArrayInputStream(packageWithoutNumbering(styles)));

		// WHEN
		TestDocuments.parse("# One\n\nText.\n\n## Two\n\n- item").accept(new DocxVisitor(document, ProjectProperties.empty()));

		// THEN
		List<XWPFParagraph> paragraphs = TestDocuments.reload(document).getParagraphs();
		assertThat(paragraphs.stream().map(XWPFParagraph::getText).collect(Collectors.toList()), contains("One", "Text.", "Two", "item"));
		assertThat(paragraphs.get(0).getNumID(), equalTo(null));
		assertThat(paragraphs.get(2).getNumID(), equalTo(null));
		// lists are still numbered
		assertThat(paragraphs.get(3).getNumID() != null, equalTo(true));
	}

	private static boolean headingPageBreak(String styles) throws IOException {
		String xml = "<w:styles " + W + "><w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style>"
				+ styles + "</w:styles>";
		return DocxStyles.install(new DocxDocument(new ByteArrayInputStream(packageWithoutNumbering(xml)))).headingPageBreak();
	}

	@Test
	public void GivenHeading1WithoutPageBreak_WhenGenerate_ThenTopHeadingsFollowEachOther() throws IOException {
		// GIVEN
		String styles = "<w:styles " + W + "><w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style>"
				+ "<w:style w:type=\"paragraph\" w:styleId=\"Heading1\"><w:name w:val=\"heading 1\"/></w:style></w:styles>";
		DocxDocument document = new DocxDocument(new ByteArrayInputStream(packageWithoutNumbering(styles)));

		// WHEN
		TestDocuments.parse("# One\n\nText.\n\n# Two\n\nText.").accept(new DocxVisitor(document, ProjectProperties.empty()));

		// THEN
		List<XWPFParagraph> paragraphs = TestDocuments.reload(document).getParagraphs();
		assertThat(paragraphs.stream().map(XWPFParagraph::getText).collect(Collectors.toList()), contains("One", "Text.", "Two", "Text."));
		for (XWPFParagraph paragraph : paragraphs) {
			assertThat(paragraph.isPageBreak(), equalTo(false));
		}
	}
}
