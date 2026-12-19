package com.jslib.md.docx;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertThrows;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DocxGeneratorTest {
	private File documentDir;

	@Before
	public void beforeTest() throws IOException {
		documentDir = Files.createTempDirectory("DocxGeneratorTest").toFile();
	}

	@After
	@SuppressWarnings("ResultOfMethodCallIgnored")
	public void afterTest() throws IOException {
		try (Stream<Path> paths = Files.walk(documentDir.toPath())) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	@Test
	public void GivenSourceDirAndLanguage_WhenExecute_ThenGenerateDocumentPerLanguageFromChapters() throws Exception {
		// GIVEN
		write("document.properties", "file.name=manual\nsource.dir=chapters\nlanguage=ro\ndocument.title=Manual\n");
		write("revisions.md", "|Author|Date|Description|\n|-|-|-|\n|A|2026-11-26|Create.|\n");
		write("chapters/02-usage.md", "# Usage");
		write("chapters/01-intro.md", "# Intro");
		write("chapters/01-intro_ro.md", "# Introducere");

		// WHEN
		new DocxGenerator().execute(documentDir);

		// THEN
		String text = text("manual.docx");
		assertThat(text.indexOf("Intro") < text.indexOf("Usage"), equalTo(true));
		assertThat(text, not(containsString("Introducere")));
		String translation = text("manual_ro.docx");
		assertThat(translation, containsString("Introducere"));
		assertThat(translation, not(containsString("Usage")));
	}

	@Test
	public void GivenOnlyMarkdownFiles_WhenExecute_ThenMergeFilesInNaturalOrderWithInferredProperties() throws Exception {
		// GIVEN
		write("10-usage.md", "# Usage");
		write("2-intro.md", "# Intro");

		// WHEN
		new DocxGenerator().execute(documentDir);

		// THEN
		String text = text("document.docx");
		assertThat(text.indexOf("Intro") < text.indexOf("Usage"), equalTo(true));
		assertThat(text, not(containsString("document.title")));
		assertThat(text, not(containsString("company.name")));
	}

	@Test
	public void GivenLanguageAndTranslationWithoutSourceDir_WhenExecute_ThenGenerateTranslatedDocumentToo() throws Exception {
		// GIVEN
		write("document.properties", "language=ro\n");
		write("01-intro.md", "# Intro");
		write("01-intro_ro.md", "# Introducere");

		// WHEN
		new DocxGenerator().execute(documentDir);

		// THEN
		String text = text("document.docx");
		assertThat(text, containsString("Intro"));
		assertThat(text, not(containsString("Introducere")));
		assertThat(text("document_ro.docx"), containsString("Introducere"));
	}

	@Test
	public void GivenLanguageWithoutTranslation_WhenExecute_ThenSkipTranslationDocument() throws Exception {
		// GIVEN
		write("document.properties", "language=ro\n");
		write("01-intro.md", "# Intro");

		// WHEN
		new DocxGenerator().execute(documentDir);

		// THEN
		assertThat(new File(documentDir, "document.docx").isFile(), equalTo(true));
		assertThat(new File(documentDir, "document_ro.docx").exists(), equalTo(false));
	}

	@Test
	public void GivenNoMarkdownFiles_WhenExecute_ThenThrowMissingDocument() {
		// WHEN
		FileNotFoundException exception = assertThrows(FileNotFoundException.class, () -> new DocxGenerator().execute(documentDir));

		// THEN
		assertThat(exception.getMessage(), containsString("document.md"));
	}

	@Test
	public void GivenBuiltInTemplate_WhenExecute_ThenGenerateDocumentWithTemplateVariablesAndContent() throws Exception {
		for (String template : new String[] { "default", "hello-world", "report", "minimal", "academic", "memo", "letter", "invoice", "quotation", "purchase-order", "delivery-note", "credit-note", "proforma-invoice", "receipt", "statement", "payment-reminder", "contract", "nda", "timesheet", "minutes", "proposal", "status-report", "release-notes", "manual", "specification", "business-plan", "charter", "risk-register", "lessons-learned", "change-request", "closure-report", "schedule", "stakeholder-register", "communication-plan", "agenda", "budget", "issue-log", "quality-plan", "handover", "kickoff", "retrospective", "requirements", "roadmap", "dashboard", "resource-plan", "procurement-plan", "change-log", "decision-log", "lessons-register", "assumptions-log", "dependency-log", "benefits-register", "action-log", "resource-request", "test-plan", "test-report", "risk-response", "escalation", "lessons-workshop", "engagement-plan", "raci", "executive-status", "risk-assessment", "issue-summary", "change-summary", "decision-summary", "lessons-summary", "assumptions-summary", "dependency-summary", "benefits-summary", "action-summary", "risk-summary", "business-case", "statement-of-work", "phase-gate", "expense-report", "incident-report", "sla", "policy", "job-description", "press-release", "cv", "sop", "newsletter", "certificate", "wbs", "project-plan", "meeting-notes", "status-update" }) {
			// GIVEN
			write("document.properties", "docx.template=" + template + "\ndocument.title=Template Title\n");
			write("document.md", "# Intro\n\nBody text.\n\n|A|B|\n|-|-|\n|1|2|\n");

			// WHEN
			new DocxGenerator().execute(documentDir);

			// THEN
			// title is in document properties of every template, not always in its text, e.g. invoice
			assertThat(template, title("document.docx"), equalTo("Template Title"));
			String text = fullText("document.docx");
			assertThat(template, text, containsString("Body text."));
			assertThat(template, text, not(containsString("{{")));
		}
	}

	@Test
	public void GivenReportTemplateAndRevisions_WhenExecute_ThenAddRevisionsRows() throws Exception {
		// GIVEN
		write("document.properties", "docx.template=report\n");
		write("revisions.md", "|Author|Date|Description|\n|-|-|-|\n|Jane|2026-11-26|Create.|\n");
		write("document.md", "# Intro");

		// WHEN
		new DocxGenerator().execute(documentDir);

		// THEN
		try (FileInputStream stream = new FileInputStream(new File(documentDir, "document.docx"))) {
			XWPFDocument document = new XWPFDocument(stream);
			assertThat(document.getTables().get(0).getText(), containsString("Create."));
		}
	}

	@SuppressWarnings("ResultOfMethodCallIgnored")
	private void write(String name, String content) throws IOException {
		File file = new File(documentDir, name);
		file.getParentFile().mkdirs();
		Files.writeString(file.toPath(), content);
	}

	/** Title from document core properties. */
	private String title(String name) throws IOException {
		try (FileInputStream stream = new FileInputStream(new File(documentDir, name)); XWPFDocument document = new XWPFDocument(stream)) {
			return document.getProperties().getCoreProperties().getTitle();
		}
	}

	/** Document text including tables, headers and footers. */
	private String fullText(String name) throws IOException {
		try (FileInputStream stream = new FileInputStream(new File(documentDir, name)); XWPFWordExtractor extractor = new XWPFWordExtractor(new XWPFDocument(stream))) {
			return extractor.getText();
		}
	}

	private String text(String name) throws IOException {
		try (FileInputStream stream = new FileInputStream(new File(documentDir, name))) {
			XWPFDocument document = new XWPFDocument(stream);
			return document.getParagraphs().stream().map(XWPFParagraph::getText).collect(Collectors.joining("\n"));
		}
	}
}
