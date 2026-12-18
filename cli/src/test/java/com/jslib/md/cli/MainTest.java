package com.jslib.md.cli;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.jslib.md.cli.Arguments.Command;

public class MainTest {
	private ByteArrayOutputStream out;
	private ByteArrayOutputStream err;
	private File dir;

	@Before
	public void beforeTest() throws IOException {
		out = new ByteArrayOutputStream();
		err = new ByteArrayOutputStream();
		dir = Files.createTempDirectory("MainTest").toFile();
	}

	@After
	public void afterTest() throws IOException {
		try (Stream<Path> paths = Files.walk(dir.toPath())) {
			for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
				Files.delete(path);
			}
		}
	}

	@Test
	public void GivenHelp_WhenRun_ThenPrintUsageAndSucceed() {
		// GIVEN
		String[] args = { "--help" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(out(), startsWith("Usage: mdt <command> [options] [working-dir]"));
	}

	@Test
	public void GivenCommandHelp_WhenRun_ThenPrintCommandUsage() {
		// GIVEN
		Command[] commands = Command.values();
		int[] exitCodes = new int[commands.length];
		String[] outputs = new String[commands.length];

		// WHEN
		for (int i = 0; i < commands.length; ++i) {
			out.reset();
			exitCodes[i] = run(commands[i].name, "--help");
			outputs[i] = out();
		}

		// THEN
		for (int i = 0; i < commands.length; ++i) {
			assertThat(exitCodes[i], equalTo(Main.EXIT_SUCCESS));
			assertThat(outputs[i], startsWith("Usage: mdt " + commands[i].name + " [options] [working-dir"));
		}
	}

	@Test
	public void GivenVersion_WhenRun_ThenPrintVersion() {
		// GIVEN
		String[] args = { "--version" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(out(), startsWith("mdt "));
	}

	@Test
	public void GivenInvalidArguments_WhenRun_ThenPrintErrorAndExitWithUsageCode() {
		// GIVEN
		String[] args = { "pdf" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_USAGE));
		assertThat(err(), equalTo("mdt: unknown command 'pdf'\nTry 'mdt --help' for more information.\n"));
	}

	@Test
	public void GivenNoMarkdownFiles_WhenRunDocx_ThenPrintErrorAndExitWithFailureCode() {
		// GIVEN
		String[] args = { "docx", dir.getPath() };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_FAILURE));
		assertThat(err(), startsWith("mdt: error: Missing source file "));
	}

	@Test
	public void GivenMarkdownTable_WhenRunXlsx_ThenGenerateWorkbook() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "table.md").toPath(), "|a|b|\n|-|-|\n|1|2|\n");
		String[] args = { "xlsx", dir.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(new File(dir, "document.xlsx").isFile(), equalTo(true));
	}

	@Test
	public void GivenDocumentTree_WhenRunXlsxRecursive_ThenGenerateWorkbookPerDocumentDirectory() throws IOException {
		// GIVEN
		File first = markdownTable("docs/first");
		File second = markdownTable("docs/nested/second");
		String[] args = { "xlsx", "--recursive", dir.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(new File(first, "document.xlsx").isFile(), equalTo(true));
		assertThat(new File(second, "document.xlsx").isFile(), equalTo(true));
	}

	@Test
	public void GivenOneBrokenDocument_WhenRunRecursive_ThenProcessOthersAndFail() throws IOException {
		// GIVEN
		File broken = new File(dir, "a-broken");
		Files.createDirectories(broken.toPath());
		Files.writeString(new File(broken, "document.properties").toPath(), "table.column.min.width=1000\n");
		File valid = markdownTable("b-valid");
		String[] args = { "xlsx", "--recursive", dir.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_FAILURE));
		assertThat(err(), startsWith("mdt: error: " + broken + ": "));
		assertThat(new File(valid, "document.xlsx").isFile(), equalTo(true));
	}

	@Test
	public void GivenNoDocumentDirectory_WhenRunRecursive_ThenFail() {
		// GIVEN
		String[] args = { "docx", "--recursive", dir.getPath() };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_FAILURE));
		assertThat(err(), equalTo("mdt: error: no document directory found in '" + dir + "'\n"));
	}

	@Test
	public void GivenGeneratedDocuments_WhenRunDocxClean_ThenDeleteGeneratedDocumentsOnly() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "document.properties").toPath(), "file.name=guide\nlanguage=ro,de\n");
		File source = file("document.md");
		File document = file("guide.docx");
		File roDocument = file("guide_ro.docx");
		File deDocument = file("guide_de.docx");
		File otherDocument = file("other.docx");
		File workbook = file("guide.xlsx");
		String[] args = { "docx", "--clean", dir.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(document.exists(), equalTo(false));
		assertThat(roDocument.exists(), equalTo(false));
		assertThat(deDocument.exists(), equalTo(false));
		assertThat(source.isFile(), equalTo(true));
		assertThat(otherDocument.isFile(), equalTo(true));
		assertThat(workbook.isFile(), equalTo(true));
	}

	@Test
	public void GivenDocumentTree_WhenRunXlsxRecursiveClean_ThenDeleteWorkbookPerDocumentDirectory() throws IOException {
		// GIVEN
		File first = markdownTable("docs/first");
		File second = markdownTable("docs/nested/second");
		assertThat(run("xlsx", "--recursive", dir.getPath(), "-q"), equalTo(Main.EXIT_SUCCESS));
		String[] args = { "xlsx", "--recursive", "--clean", dir.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(new File(first, "document.xlsx").exists(), equalTo(false));
		assertThat(new File(second, "document.xlsx").exists(), equalTo(false));
		assertThat(new File(first, "table.md").isFile(), equalTo(true));
	}

	@Test
	public void GivenDocumentTree_WhenRunDocxRecursiveClean_ThenDeleteDocumentsPerDocumentDirectory() throws IOException {
		// GIVEN
		File first = markdownTable("docs/first");
		File second = markdownTable("docs/nested/second");
		Files.writeString(new File(second, "document.properties").toPath(), "file.name=guide\nlanguage=ro\n");
		File firstDocument = new File(first, "document.docx");
		File secondDocument = new File(second, "guide.docx");
		File secondRoDocument = new File(second, "guide_ro.docx");
		File otherDocument = new File(second, "other.docx");
		for (File document : new File[] { firstDocument, secondDocument, secondRoDocument, otherDocument }) {
			Files.writeString(document.toPath(), "content");
		}
		// options before command, as typed on command line
		String[] args = { "--recursive", "--clean", "docx", dir.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(firstDocument.exists(), equalTo(false));
		assertThat(secondDocument.exists(), equalTo(false));
		assertThat(secondRoDocument.exists(), equalTo(false));
		assertThat(otherDocument.isFile(), equalTo(true));
		assertThat(new File(first, "table.md").isFile(), equalTo(true));
		assertThat(new File(second, "document.properties").isFile(), equalTo(true));
	}

	@Test
	public void GivenNothingGenerated_WhenRunClean_ThenSucceed() {
		// GIVEN
		String[] args = { "docx", "--clean", dir.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(err(), equalTo(""));
	}

	@Test
	public void GivenLanguage_WhenRunDocxClean_ThenDeleteOnlyThatLanguageDocument() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "document.properties").toPath(), "language=ro,de\n");
		File document = file("document.docx");
		File roDocument = file("document_ro.docx");
		File deDocument = file("document_de.docx");
		String[] args = { "docx", "--clean", "--language", "ro", dir.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(roDocument.exists(), equalTo(false));
		assertThat(document.isFile(), equalTo(true));
		assertThat(deDocument.isFile(), equalTo(true));
	}

	@Test
	public void GivenTranslations_WhenRunTranslateClean_ThenDeleteTranslationsOnly() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "document.properties").toPath(), "language=ro,de\n");
		File[] sources = { file("01-intro.md"), file("02-usage.md"), file("revisions.md"), new File(dir, "document.properties") };
		File[] roTranslations = { file("01-intro_ro.md"), file("02-usage_ro.md"), file("revisions_ro.md"), file("document_ro.properties") };
		File deTranslation = file("01-intro_de.md");
		File roDocument = file("document_ro.docx");
		String[] args = { "translate", "--clean", "--language=ro", dir.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		for (File translation : roTranslations) {
			assertThat(translation.getName(), translation.exists(), equalTo(false));
		}
		for (File source : sources) {
			assertThat(source.getName(), source.isFile(), equalTo(true));
		}
		assertThat(deTranslation.isFile(), equalTo(true));
		assertThat(roDocument.isFile(), equalTo(true));
	}

	@Test
	public void GivenSourceFile_WhenRunTranslateClean_ThenDeleteOnlyThatFileTranslations() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "document.properties").toPath(), "language=ro\n");
		File source = file("01-intro.md");
		File translation = file("01-intro_ro.md");
		File otherTranslation = file("02-usage_ro.md");
		String[] args = { "translate", "--clean", source.getPath(), "-q" };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(translation.exists(), equalTo(false));
		assertThat(source.isFile(), equalTo(true));
		assertThat(otherTranslation.isFile(), equalTo(true));
	}

	@Test
	public void GivenLanguageNotConfigured_WhenRunDocxClean_ThenFailAndKeepFiles() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "document.properties").toPath(), "language=ro\n");
		File frDocument = file("document_fr.docx");
		String[] args = { "docx", "--clean", "--language", "fr", dir.getPath() };

		// WHEN
		int exitCode = run(args);

		// THEN
		assertThat(exitCode, equalTo(Main.EXIT_FAILURE));
		assertThat(err(), equalTo("mdt: error: Language fr is not in language project property: ro.\n"));
		assertThat(frDocument.isFile(), equalTo(true));
	}

	@Test
	public void GivenNoSources_WhenRunTranslate_ThenFail() {
		// GIVEN
		String[] args = { "translate", dir.getPath() };

		// WHEN
		int exitCode = run(args);

		// THEN
		// fails on missing API key or, if a key is configured, on missing source files
		assertThat(exitCode, equalTo(Main.EXIT_FAILURE));
		assertThat(err(), containsString("mdt: error: "));
	}

	@Test
	public void GivenManualSource_WhenRunMan_ThenGenerateManualPage() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "tool.1.md").toPath(), "# TOOL(1) — User Commands\n\n## NAME\n\ntool — a tool\n");

		// WHEN
		int plainExitCode = run("man", dir.getPath());
		int gzipExitCode = run("man", "--gzip", dir.getPath());

		// THEN
		assertThat(err(), equalTo(""));
		assertThat(plainExitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(gzipExitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(Files.readString(new File(dir, "tool.1").toPath()), startsWith(".TH TOOL 1 "));
		assertThat(new File(dir, "tool.1.gz").isFile(), equalTo(true));

		// WHEN
		int cleanExitCode = run("man", "--clean", dir.getPath());

		// THEN
		assertThat(cleanExitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(new File(dir, "tool.1").exists(), equalTo(false));
		assertThat(new File(dir, "tool.1.gz").exists(), equalTo(false));
	}

	@Test
	public void GivenSetVersion_WhenRunMan_ThenAppendVersionToFooter() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "tool.1.md").toPath(), "# TOOL(1) — User Commands\n\ntool\n\n## NAME\n\ntool — a tool\n");

		// WHEN
		int exitCode = run("man", "--set-version", "1.2.0", dir.getPath());

		// THEN
		assertThat(err(), equalTo(""));
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(Files.readString(new File(dir, "tool.1").toPath()), startsWith(".TH TOOL 1 \"\" \"tool 1.2.0\" \"User Commands\"\n"));
	}

	@Test
	public void GivenNoManualSource_WhenRunMan_ThenPrintErrorAndExitWithFailureCode() {
		int exitCode = run("man", dir.getPath());
		assertThat(exitCode, equalTo(Main.EXIT_FAILURE));
		assertThat(err(), startsWith("mdt: error: Missing manual source"));
	}

	private File file(String name) throws IOException {
		File file = new File(dir, name);
		Files.writeString(file.toPath(), "content");
		return file;
	}

	private File markdownTable(String path) throws IOException {
		File documentDir = new File(dir, path);
		Files.createDirectories(documentDir.toPath());
		Files.writeString(new File(documentDir, "table.md").toPath(), "|a|b|\n|-|-|\n|1|2|\n");
		return documentDir;
	}

	private int run(String... args) {
		return Main.run(new PrintStream(out, true, UTF_8), new PrintStream(err, true, UTF_8), args);
	}

	private String out() {
		return out.toString(UTF_8).replace(System.lineSeparator(), "\n");
	}

	private String err() {
		return err.toString(UTF_8).replace(System.lineSeparator(), "\n");
	}

	@Test
	public void GivenListTemplates_WhenRun_ThenPrintBuiltInAndUserDefinedSections() {
		// WHEN
		int exitCode = run("docx", "--list-templates");

		// THEN
		String output = out();
		assertThat(exitCode, equalTo(Main.EXIT_SUCCESS));
		assertThat(output, startsWith("Built-in templates:"));
		// names are padded to the longest template name
		assertThat(output.matches("(?s).*\\n  default +General document.*"), equalTo(true));
		assertThat(output.matches("(?s).*\\n  report +\\S.*"), equalTo(true));
		assertThat(output, containsString("User defined templates:"));
		// descriptions and variables are wrapped to list width
		for (String line : output.substring(0, output.indexOf("User defined templates:")).split("\\R")) {
			assertThat(line, line.length() <= 80, equalTo(true));
		}
	}

	@Test
	public void GivenListTemplates_WhenRun_ThenPrintVariablesOfEveryTemplate() {
		// WHEN
		run("docx", "--list-templates");

		// THEN
		String output = out();
		assertThat(output, containsString("Variables: "));
		assertThat(output, containsString("invoice.number"));
		assertThat(output, containsString("letter.place"));
		for (String line : output.split("\\R")) {
			if (line.strip().startsWith("Variables:")) {
				assertThat(line, line.length() <= 80, equalTo(true));
			}
		}
	}

	@Test
	public void GivenWords_WhenWrap_ThenWrapAtListWidthWithHangingIndent() {
		// GIVEN
		java.util.List<String> words = java.util.Collections.nCopies(20, "company.registration");

		// WHEN
		String[] lines = Main.wrap("    ", "Variables: ", words).split("\\R");

		// THEN
		assertThat(lines[0], startsWith("    Variables: company.registration, "));
		assertThat(lines[1], startsWith("    company.registration"));
		for (String line : lines) {
			assertThat(line, line.length() <= 80, equalTo(true));
		}
		assertThat(Main.wrap("", "Variables: ", java.util.List.of()), startsWith("Variables: none"));
	}

	@Test
	public void GivenText_WhenWrap_ThenWrapAtListWidthAfterPrefix() {
		// GIVEN
		String text = String.join(" ", java.util.Collections.nCopies(30, "word"));

		// WHEN
		String[] lines = Main.wrap("  name  ", "        ", text).split("\\R");

		// THEN
		assertThat(lines[0], startsWith("  name  word word "));
		assertThat(lines[1], startsWith("        word"));
		for (String line : lines) {
			assertThat(line, line.length() <= 80, equalTo(true));
		}
		assertThat(Main.wrap("  name  ", "        ", "Short text"), equalTo("  name  Short text" + System.lineSeparator()));
	}

	@Test
	public void GivenSampleOption_WhenRun_ThenWriteSampleToNewDirectory() {
		// GIVEN
		File sampleDir = new File(dir, "my-invoice");

		// WHEN
		int exitCode = run("docx", "--sample", "invoice", sampleDir.getPath());

		// THEN
		assertThat(exitCode, equalTo(0));
		assertThat(out(), startsWith("Sample of invoice template written to "));
		assertThat(out(), containsString("  document.properties\n  document.md\n"));
		assertThat(new File(sampleDir, "document.properties").isFile(), equalTo(true));
		assertThat(new File(sampleDir, "document.md").isFile(), equalTo(true));

		// WHEN
		exitCode = run("docx", "--sample", "invoice", sampleDir.getPath());

		// THEN
		assertThat(exitCode, equalTo(1));
		assertThat(err(), containsString("already exists"));
	}
}
