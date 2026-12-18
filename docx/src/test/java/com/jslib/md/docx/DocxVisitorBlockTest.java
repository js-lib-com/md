package com.jslib.md.docx;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.poi.xwpf.usermodel.Borders;
import org.apache.poi.xwpf.usermodel.XWPFAbstractNum;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFNum;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.Before;
import org.junit.Test;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTBr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTLvl;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STLineSpacingRule;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STBrType;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STNumberFormat;

import com.jslib.md.ProjectProperties;
import com.jslib.md.docx.xml.DocxDocument;

public class DocxVisitorBlockTest {
	private XWPFDocument document;
	private int templateParagraphsCount;

	@Before
	public void beforeTest() throws IOException {
		document = TestDocuments.reload(TestDocuments.template());
		templateParagraphsCount = document.getParagraphs().size();
	}

	@Test
	public void GivenTemplateNumbering_WhenCreateVisitor_ThenNumberingIdsAreUnique() throws IOException {
		// GIVEN
		String markdown = "- item";

		// WHEN
		generate(markdown);

		// THEN
		// identifiers are still unique after a save / reload round trip
		XWPFDocument reloaded = document;
		List<BigInteger> abstractIds = reloaded.getNumbering().getAbstractNums().stream().map(a -> a.getCTAbstractNum().getAbstractNumId()).collect(Collectors.toList());
		List<BigInteger> numIds = reloaded.getNumbering().getNums().stream().map(n -> n.getCTNum().getNumId()).collect(Collectors.toList());
		assertThat(new HashSet<>(abstractIds), hasSize(abstractIds.size()));
		assertThat(new HashSet<>(numIds), hasSize(numIds.size()));
	}

	@Test
	public void GivenNestedBulletList_WhenVisit_ThenSetLevelsAndBulletFormat() throws IOException {
		// GIVEN
		String markdown = "- one\n  - one.one\n    - one.one.one\n- two";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(texts(paragraphs), contains("one", "one.one", "one.one.one", "two"));
		assertThat(levels(paragraphs), contains(0, 1, 2, 0));
		assertThat(numIds(paragraphs).size(), equalTo(1));
		assertThat(format(paragraphs.get(0)), equalTo(STNumberFormat.BULLET));
	}

	@Test
	public void GivenOrderedLists_WhenVisit_ThenUseDecimalFormatAndRestartEveryList() throws IOException {
		// GIVEN
		String markdown = "1. first\n2. second\n\nParagraph.\n\n3. third\n4. fourth";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		List<XWPFParagraph> items = Arrays.asList(paragraphs.get(0), paragraphs.get(1), paragraphs.get(3), paragraphs.get(4));
		assertThat(texts(items), contains("first", "second", "third", "fourth"));
		assertThat(format(items.get(0)), equalTo(STNumberFormat.DECIMAL));
		assertThat(items.get(0).getNumID(), equalTo(items.get(1).getNumID()));
		assertThat(items.get(2).getNumID(), not(equalTo(items.get(0).getNumID())));
		assertThat(startOverride(items.get(0)), equalTo(BigInteger.ONE));
		assertThat(startOverride(items.get(2)), equalTo(BigInteger.valueOf(3)));
	}

	@Test
	public void GivenOrderedListNestedInBulletList_WhenVisit_ThenUseOrderedNumberingOnNestedLevel() throws IOException {
		// GIVEN
		String markdown = "- bullet\n  1. ordered\n  2. ordered\n- bullet";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(levels(paragraphs), contains(0, 1, 1, 0));
		assertThat(format(paragraphs.get(0)), equalTo(STNumberFormat.BULLET));
		assertThat(format(paragraphs.get(1)), equalTo(STNumberFormat.LOWER_LETTER));
		assertThat(paragraphs.get(3).getNumID(), equalTo(paragraphs.get(0).getNumID()));
	}

	@Test
	public void GivenFencedCodeAsFirstListItemBlock_WhenVisit_ThenRenderCode() throws IOException {
		// GIVEN
		String markdown = "- ```\n  code line\n  ```\n- item";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		List<String> texts = texts(paragraphs);
		assertThat(texts.contains("code line"), equalTo(true));
		XWPFParagraph code = paragraphs.get(texts.indexOf("code line"));
		assertThat(code.getIndentationLeft(), equalTo(DocxNumbering.textIndent(0)));
	}

	@Test
	public void GivenFencedCodeAfterListItemText_WhenVisit_ThenRenderCodeIndented() throws IOException {
		// GIVEN
		String markdown = "- step:\n\n  ```\n  code line\n  ```\n";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(texts(paragraphs).subList(0, 2), contains("step:", "code line"));
		assertThat(paragraphs.get(1).getIndentationLeft(), equalTo(DocxNumbering.textIndent(0)));
	}

	@Test
	public void GivenEmptyListItem_WhenVisit_ThenFollowingParagraphIsNotListItem() throws IOException {
		// GIVEN
		String markdown = "-\n\nParagraph.";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		XWPFParagraph last = paragraphs.get(paragraphs.size() - 1);
		assertThat(last.getText(), equalTo("Paragraph."));
		assertThat(last.getNumID(), equalTo(null));
	}

	@Test
	public void GivenIndentedCodeBlock_WhenVisit_ThenRenderLikeFencedCode() throws IOException {
		// GIVEN
		String indentedMarkdown = "Text:\n\n    int x = 1;\n      return x;\n";
		String fencedMarkdown = "Text:\n\n```\nint x = 1;\n  return x;\n```\n";

		// WHEN
		List<XWPFParagraph> indented = generate(indentedMarkdown);
		beforeTest();
		List<XWPFParagraph> fenced = generate(fencedMarkdown);

		// THEN
		assertThat(texts(indented), equalTo(texts(fenced)));
		assertThat(texts(indented).subList(1, 3), contains("int x = 1;", "  return x;"));
		assertThat(indented.get(1).getStyle(), equalTo("NoSpacing"));
		assertThat(indented.get(1).getRuns().get(0).getFontFamily(), equalTo("Consolas"));
		assertThat(indented.get(1).getBorderLeft(), equalTo(Borders.SINGLE));
	}

	@Test
	public void GivenThematicBreak_WhenVisit_ThenAddParagraphWithBottomBorder() throws IOException {
		// GIVEN
		String markdown = "Before.\n\n***\n\nAfter.";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(texts(paragraphs), contains("Before.", "", "After."));
		assertThat(paragraphs.get(1).getBorderBottom(), equalTo(Borders.SINGLE));
		assertThat(paragraphs.get(2).getBorderBottom(), equalTo(Borders.NONE));
	}

	@Test
	public void GivenHtmlComment_WhenVisit_ThenIgnore() throws IOException {
		// GIVEN
		String markdown = "Before.\n\n<!-- author note\nspanning lines -->\n\nAfter.";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(texts(paragraphs), contains("Before.", "After."));
	}

	@Test
	public void GivenHtmlPageBreak_WhenVisit_ThenAddPageBreak() throws IOException {
		// GIVEN
		String markdown = "Before.\n\n<div style=\"page-break-after: always\"></div>\n\nAfter.";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(paragraphs, hasSize(3));
		CTBr br = paragraphs.get(1).getRuns().get(0).getCTR().getBrArray(0);
		assertThat(br.getType(), equalTo(STBrType.PAGE));
	}

	@Test
	public void GivenHtmlBlock_WhenVisit_ThenRenderPlainTextPerBlockElement() throws IOException {
		// GIVEN
		String markdown = "<div align=\"center\">\n<p>First <b>bold</b>\nline &amp; more</p>\n<p>Second&nbsp;line</p>\n</div>\n";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(texts(paragraphs), contains("First bold line & more", "Second line"));
	}

	@Test
	public void GivenHeadingLevelsFiveAndSix_WhenVisit_ThenUseHeadingStylesAndNumbering() throws IOException {
		// GIVEN
		String markdown = "# H1\n## H2\n### H3\n#### H4\n##### H5\n###### H6";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(paragraphs.stream().map(XWPFParagraph::getStyle).collect(Collectors.toList()), contains("Heading1", "Heading2", "Heading3", "Heading4", "Heading5", "Heading6"));
		assertThat(levels(paragraphs), contains(0, 1, 2, 3, 4, 5));
		assertThat(lvlText(paragraphs.get(5)), equalTo("%1.%2.%3.%4.%5.%6"));
		// number followed by space so that long numbers, e.g. 1.1.1, are not glued to heading text
		for (XWPFParagraph paragraph : paragraphs) {
			CTLvl lvl = lvl(paragraph);
			assertThat(lvl.xmlText(), containsString("suff w:val=\"space\""));
			assertThat(lvl.isSetPPr(), equalTo(false));
		}
	}

	@Test
	public void GivenList_WhenVisit_ThenNumberFollowedByTabToHangingIndent() throws IOException {
		// GIVEN
		String markdown = "- item";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		CTLvl lvl = lvl(paragraphs.get(0));
		assertThat(lvl.xmlText(), not(containsString("suff")));
		assertThat(lvl.getPPr().getInd().getLeft(), equalTo(BigInteger.valueOf(DocxNumbering.textIndent(0))));
	}

	@Test
	public void GivenBlockQuote_WhenVisit_ThenUseQuoteStylesAddedToDocument() throws IOException {
		// GIVEN
		String markdown = "> quoted";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(paragraphs.get(0).getStyle(), equalTo("IntenseQuote"));
		// style resources with several styles are added as top level styles, not nested
		for (String styleId : new String[]{"Quote", "QuoteChar", "IntenseQuote", "IntenseQuoteChar"}) {
			assertThat(styleId, document.getStyles().styleExist(styleId), equalTo(true));
		}
	}

	@Test
	public void GivenBlockQuoteWithSeveralParagraphs_WhenVisit_ThenAllParagraphsUseQuoteStyle() throws IOException {
		// GIVEN
		String markdown = "> first\n>\n> second\n\nafter";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		assertThat(texts(paragraphs), contains("first", "second", "after"));
		assertThat(paragraphs.get(0).getStyle(), equalTo("IntenseQuote"));
		assertThat(paragraphs.get(1).getStyle(), equalTo("IntenseQuote"));
		assertThat(paragraphs.get(2).getStyle(), not(equalTo("IntenseQuote")));
	}

	@Test
	public void GivenMissingAndUnsupportedImages_WhenVisit_ThenSkipImagesAndKeepCaptions() throws IOException {
		// GIVEN
		File imagesDir = Files.createTempDirectory("DocxVisitorBlockTest").toFile();
		File svg = new File(imagesDir, "drawing.svg");
		Files.writeString(svg.toPath(), "<svg xmlns=\"http://www.w3.org/2000/svg\"/>");
		String markdown = "![missing](missing.png)\n\n![vector](drawing.svg)";

		// WHEN
		DocxDocument docx = TestDocuments.template();
		DocxVisitor visitor = new DocxVisitor(docx, ProjectProperties.empty(), imagesDir);
		visitor.setFigureLabel("Figura");
		TestDocuments.parse(markdown).accept(visitor);
		document = TestDocuments.reload(docx);
		List<XWPFParagraph> paragraphs = document.getParagraphs();
		List<XWPFParagraph> generated = new ArrayList<>(paragraphs.subList(templateParagraphsCount, paragraphs.size()));

		// THEN
		assertThat(document.getAllPictures(), hasSize(0));
		assertThat(texts(generated).stream().filter(text -> !text.isEmpty()).collect(Collectors.toList()), contains("Figura 1 - missing", "Figura 2 - vector"));
		svg.delete();
		imagesDir.delete();
	}

	@Test
	public void GivenDocumentEndingWithTable_WhenVisit_ThenHideAndCollapseParagraphAfterTable() throws IOException {
		// GIVEN
		String markdown = "Text.\n\n|a|b|\n|-|-|\n|1|2|\n";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		CTPPr pPr = paragraphs.get(paragraphs.size() - 1).getCTP().getPPr();
		assertThat(pPr.getSpacing().getLine(), equalTo(BigInteger.valueOf(20)));
		assertThat(pPr.getSpacing().getLineRule(), equalTo(STLineSpacingRule.EXACT));
		assertThat(((BigInteger) pPr.getRPr().getSzArray(0).getVal()).intValue(), equalTo(2));
		assertThat(pPr.getRPr().sizeOfVanishArray(), equalTo(1));
	}

	@Test
	public void GivenTableFollowedByText_WhenVisit_ThenKeepParagraphAfterTable() throws IOException {
		// GIVEN
		String markdown = "|a|b|\n|-|-|\n|1|2|\n\nText.";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		XWPFParagraph space = paragraphs.get(paragraphs.size() - 2);
		assertThat(space.getText(), equalTo(""));
		assertThat(space.getCTP().getPPr().getSpacing().isSetLine(), equalTo(false));
		assertThat(space.getCTP().getPPr().isSetRPr(), equalTo(false));
	}

	// --------------------------------------------------------------------------------------------

	private List<XWPFParagraph> generate(String markdown) throws IOException {
		document = TestDocuments.generate(markdown, ProjectProperties.empty());
		List<XWPFParagraph> paragraphs = document.getParagraphs();
		return new ArrayList<>(paragraphs.subList(templateParagraphsCount, paragraphs.size()));
	}

	private static List<String> texts(List<XWPFParagraph> paragraphs) {
		return paragraphs.stream().map(XWPFParagraph::getText).collect(Collectors.toList());
	}

	private static List<Integer> levels(List<XWPFParagraph> paragraphs) {
		return paragraphs.stream().map(p -> p.getNumIlvl().intValue()).collect(Collectors.toList());
	}

	private static Set<BigInteger> numIds(List<XWPFParagraph> paragraphs) {
		return paragraphs.stream().map(XWPFParagraph::getNumID).collect(Collectors.toSet());
	}

	private XWPFAbstractNum abstractNum(XWPFParagraph paragraph) {
		BigInteger abstractNumId = document.getNumbering().getAbstractNumID(paragraph.getNumID());
		return document.getNumbering().getAbstractNum(abstractNumId);
	}

	private STNumberFormat.Enum format(XWPFParagraph paragraph) {
		return abstractNum(paragraph).getCTAbstractNum().getLvlArray(paragraph.getNumIlvl().intValue()).getNumFmt().getVal();
	}

	private String lvlText(XWPFParagraph paragraph) {
		return lvl(paragraph).getLvlText().getVal();
	}

	private CTLvl lvl(XWPFParagraph paragraph) {
		return abstractNum(paragraph).getCTAbstractNum().getLvlArray(paragraph.getNumIlvl().intValue());
	}

	private BigInteger startOverride(XWPFParagraph paragraph) {
		XWPFNum num = document.getNumbering().getNum(paragraph.getNumID());
		return num.getCTNum().getLvlOverrideArray(0).getStartOverride().getVal();
	}

	@Test
	public void GivenTemplateHeading1PageBreakBefore_WhenVisitTopHeadings_ThenOnlyFirstHeadingOverridesPageBreak() throws IOException {
		// GIVEN
		String markdown = "# One\n\nText.\n\n# Two\n\nText.\n\n# Three";

		// WHEN
		List<XWPFParagraph> paragraphs = generate(markdown);

		// THEN
		// no page break paragraphs; heading 1 style breaks page, except for first heading which keeps template page
		assertThat(texts(paragraphs), contains("One", "Text.", "Two", "Text.", "Three"));
		assertThat(paragraphs.get(0).getCTP().xmlText(), containsString("pageBreakBefore w:val=\"0\""));
		assertThat(paragraphs.get(2).getCTP().getPPr().isSetPageBreakBefore(), equalTo(false));
		assertThat(paragraphs.get(4).getCTP().getPPr().isSetPageBreakBefore(), equalTo(false));
		assertThat(document.getStyles().getStyle(paragraphs.get(2).getStyle()).getCTStyle().getPPr().isSetPageBreakBefore(), equalTo(true));
	}
}
