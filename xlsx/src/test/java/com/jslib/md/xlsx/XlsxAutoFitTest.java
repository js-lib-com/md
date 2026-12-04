package com.jslib.md.xlsx;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThrows;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Objects;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class XlsxAutoFitTest {
	// longest lines 4 and 19 characters; at 100 characters every cell fits on one line
	private static final String TABLE = "|Name|Description|\n|-|-|\n|a|long long long text|\n";

	private File documentDir;
	private Workbook workbook;

	@Before
	public void beforeTest() throws IOException {
		documentDir = Files.createTempDirectory("XlsxAutoFitTest").toFile();
	}

	@After
	@SuppressWarnings("ResultOfMethodCallIgnored")
	public void afterTest() throws IOException {
		if (workbook != null) {
			workbook.close();
		}
		for (File file : Objects.requireNonNull(documentDir.listFiles())) {
			file.delete();
		}
		documentDir.delete();
	}

	@Test
	public void GivenAutoFit_WhenExecute_ThenKeepCompactColumnAtLongestLinePlusSlack() throws Exception {
		// GIVEN
		String projectProperties = "table.auto.fit=true\n";

		// WHEN
		Sheet sheet = generate(projectProperties, TABLE);

		// THEN
		// default table width of 100 characters, in 1/256 of character: first column longest line, 4, is less than minimal
		// width of 10 so it takes only that plus 1 character slack; second column takes width left
		assertThat(sheet.getColumnWidth(0), equalTo(5 * 256));
		assertThat(sheet.getColumnWidth(1), equalTo(95 * 256));
	}

	@Test
	public void GivenAutoFitWithMinWidthAndTableWidth_WhenExecute_ThenApplyBoth() throws Exception {
		// GIVEN
		String projectProperties = "table.auto.fit=true\ntable.column.min.width=25\nxlsx.table.width=120\n";

		// WHEN
		Sheet sheet = generate(projectProperties, TABLE);

		// THEN
		// minimal width 25% of 120 is 30 characters, more than longest lines 4 and 19, so both columns are compact: 5 and 21
		// with slack, then 94 characters left are shared as 4 to 19
		assertThat(sheet.getColumnWidth(0), equalTo(21 * 256));
		assertThat(sheet.getColumnWidth(1), equalTo(99 * 256));
	}

	@Test
	public void GivenAutoFitAndSeveralTables_WhenExecute_ThenMeasureAllRows() throws Exception {
		// GIVEN
		// second table header is skipped and its body rows are appended to sheet
		String projectProperties = "table.auto.fit=true\ntable.column.min.width=0\n";
		String markdown = TABLE + "\n|Name|Description|\n|-|-|\n|longer name value|x|\n";

		// WHEN
		Sheet sheet = generate(projectProperties, markdown);

		// THEN
		// longest lines 17, from appended row, and 19; 64 characters left shared as 17 to 19, that is, 47 and 53
		assertThat(sheet.getColumnWidth(0), equalTo(47 * 256));
		assertThat(sheet.getColumnWidth(1), equalTo(53 * 256));
	}

	@Test
	public void GivenColumnWithFewLongCells_WhenExecute_ThenAvoidTallNarrowCells() throws Exception {
		// GIVEN
		// code column is mostly short but two cells hold long sentences
		String sentence = "this cell holds a rather long explanation that would wrap into a tall and narrow block of text";
		String table = "|Code|Description|\n|-|-|\n|A1|short description of the item|\n|A2|another short description|\n|A3|yet another short one|\n|"
				+ sentence + "|x|\n|" + sentence + "|y|\n";

		// WHEN
		Sheet sheet = generate("table.auto.fit=true\n", table);

		// THEN
		// long cells get most of the 100 characters, description still fits on one line
		assertThat(sheet.getColumnWidth(0) > 50 * 256, equalTo(true));
		assertThat(sheet.getColumnWidth(1) >= "short description of the item".length() * 256, equalTo(true));
	}

	@Test
	public void GivenAutoFit_WhenExecute_ThenWrapAllCellsAlignedTop() throws Exception {
		// GIVEN
		String projectProperties = "table.auto.fit=true\n";

		// WHEN
		Sheet sheet = generate(projectProperties, TABLE);

		// THEN
		for (int row = 0; row < 2; ++row) {
			for (int column = 0; column < 2; ++column) {
				assertThat(sheet.getRow(row).getCell(column).getCellStyle().getWrapText(), equalTo(true));
				assertThat(sheet.getRow(row).getCell(column).getCellStyle().getVerticalAlignment(), equalTo(VerticalAlignment.TOP));
			}
		}
	}

	@Test
	public void GivenAutoFitNotSet_WhenExecute_ThenWrap() throws Exception {
		// GIVEN
		String projectProperties = "";

		// WHEN
		Sheet sheet = generate(projectProperties, TABLE);

		// THEN
		assertThat(sheet.getRow(1).getCell(1).getCellStyle().getWrapText(), equalTo(true));
	}

	@Test
	public void GivenAutoFitDisabled_WhenExecute_ThenDoNotWrap() throws Exception {
		// GIVEN
		String projectProperties = "table.auto.fit=false\n";

		// WHEN
		Sheet sheet = generate(projectProperties, TABLE);

		// THEN
		assertThat(sheet.getRow(1).getCell(1).getCellStyle().getWrapText(), equalTo(false));
	}

	@Test
	public void GivenInvalidTableWidth_WhenExecute_ThenThrow() {
		// GIVEN
		String projectProperties = "table.auto.fit=true\nxlsx.table.width=wide\n";

		// WHEN
		IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> generate(projectProperties, TABLE));

		// THEN
		assertThat(exception.getMessage(), containsString("xlsx.table.width=wide"));
	}

	private Sheet generate(String projectProperties, String markdown) throws Exception {
		Files.write(new File(documentDir, "document.properties").toPath(), projectProperties.getBytes(StandardCharsets.UTF_8));
		Files.write(new File(documentDir, "table.md").toPath(), markdown.getBytes(StandardCharsets.UTF_8));
		new XlsxGenerator().execute(documentDir);
		try (FileInputStream stream = new FileInputStream(new File(documentDir, "document.xlsx"))) {
			workbook = new XSSFWorkbook(stream);
		}
		return workbook.getSheet("table");
	}
}
