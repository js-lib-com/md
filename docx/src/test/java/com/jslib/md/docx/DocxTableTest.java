package com.jslib.md.docx;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThrows;

import java.io.IOException;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.junit.Before;
import org.junit.Test;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTblGridCol;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblLayoutType;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth;

import com.jslib.md.ProjectProperties;

public class DocxTableTest {
	// all cells fit on one line; first column is compact, 4 characters plus 1 slack and cell margins, and second column takes width left
	private static final String TABLE = "|Name|Description|\n|-|-|\n|a|long long long text|\n";

	private Properties properties;

	@Before
	public void beforeTest() {
		properties = new Properties();
	}

	@Test
	public void GivenAutoFit_WhenVisitTable_ThenSetPercentWidthsAndFixedLayout() throws Exception {
		// GIVEN
		properties.setProperty("table.auto.fit", "true");
		String markdown = TABLE;

		// WHEN
		XWPFTable table = table(markdown);

		// THEN
		assertThat(table.getCTTbl().getTblPr().getTblLayout().getType(), equalTo(STTblLayoutType.FIXED));
		for (XWPFTableRow row : table.getRows()) {
			assertThat(cellWidths(row), contains("pct:425", "pct:4575"));
			assertThat(row.getCell(0).getCTTc().getTcPr().isSetNoWrap(), equalTo(false));
		}

		BigInteger contentWidth = contentWidth(table.getBody().getXWPFDocument());
		List<BigInteger> grid = gridWidths(table);
		assertThat(grid.size(), equalTo(2));
		assertThat(grid.get(0), equalTo(contentWidth.multiply(BigInteger.valueOf(425)).divide(BigInteger.valueOf(5000))));
		assertThat(grid.get(1), equalTo(contentWidth.multiply(BigInteger.valueOf(4575)).divide(BigInteger.valueOf(5000))));
	}

	@Test
	public void GivenAutoFitWithMinWidth_WhenVisitTable_ThenKeepCompactColumnAtLongestLinePlusSlack() throws Exception {
		// GIVEN
		properties.setProperty("table.auto.fit", "true");
		properties.setProperty("table.column.min.width", "25");
		String markdown = TABLE;

		// WHEN
		XWPFTable table = table(markdown);

		// THEN
		// first column longest line is less than 25% of text width so minimal width does not apply
		assertThat(cellWidths(table.getRow(1)), contains("pct:425", "pct:4575"));
	}

	private static final String SENTENCE = "this cell holds a rather long explanation that would wrap into a tall and narrow block of text";
	// code column is mostly short but two cells hold long sentences
	private static final String TABLE_WITH_LONG_CELLS = "|Code|Description|\n|-|-|\n|A1|short description of the item|\n|A2|another short description|\n|A3|yet another short one|\n|"
			+ SENTENCE + "|x|\n|" + SENTENCE + "|y|\n";

	@Test
	public void GivenColumnWithFewLongCells_WhenVisitTable_ThenAvoidTallNarrowCells() throws Exception {
		// GIVEN
		properties.setProperty("table.auto.fit", "true");
		String markdown = TABLE_WITH_LONG_CELLS;

		// WHEN
		XWPFTable table = table(markdown);

		// THEN
		// average based fit gave code column about 30% of width; long cells now get most of it
		List<String> widths = cellWidths(table.getRow(1));
		int codeWidth = Integer.parseInt(widths.get(0).substring("pct:".length()));
		assertThat(codeWidth > 2500, equalTo(true));
	}

	@Test
	public void GivenAutoFitNotSet_WhenVisitTable_ThenAutoFitColumns() throws Exception {
		// GIVEN
		String markdown = TABLE;

		// WHEN
		XWPFTable table = table(markdown);

		// THEN
		assertThat(table.getRow(1).getCell(0).getCTTc().getTcPr().isSetTcW(), equalTo(true));
		assertThat(table.getRow(1).getCell(0).getCTTc().getTcPr().isSetNoWrap(), equalTo(false));
	}

	@Test
	public void GivenAutoFitDisabled_WhenVisitTable_ThenKeepNoWrapColumns() throws Exception {
		// GIVEN
		properties.setProperty("table.auto.fit", "false");
		String markdown = TABLE;

		// WHEN
		XWPFTable table = table(markdown);

		// THEN
		assertThat(table.getCTTbl().getTblPr().getTblLayout(), nullValue());
		assertThat(table.getRow(1).getCell(0).getCTTc().getTcPr().isSetNoWrap(), equalTo(true));
		assertThat(table.getRow(1).getCell(0).getCTTc().getTcPr().isSetTcW(), equalTo(false));
	}

	@Test
	public void GivenInvalidMinWidth_WhenCreateProjectProperties_ThenThrow() {
		// GIVEN
		properties.setProperty("table.column.min.width", "150");

		// WHEN
		IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new ProjectProperties(properties));

		// THEN
		assertThat(exception.getMessage(), notNullValue());
	}

	@Test
	public void GivenTableWithHeader_WhenVisitTable_ThenHeaderRowRepeatsAndKeepsWithFirstBodyRow() throws Exception {
		// GIVEN
		String markdown = TABLE;

		// WHEN
		XWPFTable table = table(markdown);

		// THEN
		XWPFTableRow header = table.getRow(0);
		assertThat(header.isRepeatHeader(), equalTo(true));
		assertThat(header.isCantSplitRow(), equalTo(true));
		for (XWPFTableCell cell : header.getTableCells()) {
			assertThat(cell.getParagraphs().get(0).getCTP().getPPr().isSetKeepNext(), equalTo(true));
		}

		XWPFTableRow body = table.getRow(1);
		assertThat(body.isRepeatHeader(), equalTo(false));
		assertThat(body.isCantSplitRow(), equalTo(false));
		for (XWPFTableCell cell : body.getTableCells()) {
			CTPPr pPr = cell.getParagraphs().get(0).getCTP().getPPr();
			assertThat(pPr != null && pPr.isSetKeepNext(), equalTo(false));
		}
	}

	private XWPFTable table(String markdown) throws IOException {
		int tablesCount = TestDocuments.reload(TestDocuments.template()).getTables().size();
		XWPFDocument reloaded = TestDocuments.generate(markdown, new ProjectProperties(properties));
		assertThat(reloaded.getTables().size(), equalTo(tablesCount + 1));
		return reloaded.getTables().get(tablesCount);
	}

	private static List<String> cellWidths(XWPFTableRow row) {
		List<String> widths = new ArrayList<>();
		for (XWPFTableCell cell : row.getTableCells()) {
			CTTcPr tcPr = cell.getCTTc().getTcPr();
			STTblWidth.Enum type = tcPr.getTcW().getType();
			widths.add((type == STTblWidth.PCT ? "pct" : type.toString()) + ":" + tcPr.getTcW().getW());
		}
		return widths;
	}

	private static List<BigInteger> gridWidths(XWPFTable table) {
		List<BigInteger> widths = new ArrayList<>();
		for (CTTblGridCol col : table.getCTTbl().getTblGrid().getGridColList()) {
			widths.add(new BigInteger(col.getW().toString()));
		}
		return widths;
	}

	private static BigInteger contentWidth(XWPFDocument document) {
		CTSectPr sectPr = document.getDocument().getBody().getSectPr();
		BigInteger page = new BigInteger(sectPr.getPgSz().getW().toString());
		return page.subtract(new BigInteger(sectPr.getPgMar().getLeft().toString())).subtract(new BigInteger(sectPr.getPgMar().getRight().toString()));
	}
}
