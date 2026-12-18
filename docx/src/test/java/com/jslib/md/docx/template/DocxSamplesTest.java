package com.jslib.md.docx.template;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertThrows;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.jslib.md.DocumentDefaults;
import com.jslib.md.docx.DocxGenerator;

public class DocxSamplesTest {
	private File dir;

	@Before
	public void beforeTest() throws IOException {
		dir = Files.createTempDirectory("DocxSamplesTest").toFile();
	}

	@After
	@SuppressWarnings("ResultOfMethodCallIgnored")
	public void afterTest() throws IOException {
		try (Stream<Path> paths = Files.walk(dir.toPath())) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	/**
	 * Every built-in template has a sample that selects it, sets every variable it uses, except those with document
	 * defaults, and generates a document without unresolved variables.
	 */
	@Test
	public void GivenEveryBuiltInTemplate_WhenWriteAndGenerateSample_ThenDocumentUsesAllTemplateVariables() throws Exception {
		for (String template : DocxTemplate.builtInTemplates().keySet()) {
			// GIVEN
			File sampleDir = new File(dir, template);

			// WHEN
			DocxSamples.write(template, sampleDir);
			new DocxGenerator().execute(sampleDir);

			// THEN
			Properties properties = new Properties();
			try (InputStream stream = new FileInputStream(new File(sampleDir, "document.properties"))) {
				properties.load(stream);
			}
			assertThat(template, properties.getProperty("docx.template"), equalTo(template));
			Set<String> unset = new TreeSet<>(DocxTemplate.builtInVariables(template));
			unset.removeAll(properties.stringPropertyNames());
			unset.removeAll(Set.of(DocumentDefaults.AUTHOR, DocumentDefaults.DATE));
			assertThat(template + " sample misses variables " + unset, unset, empty());

			try (XWPFDocument document = new XWPFDocument(new FileInputStream(new File(sampleDir, "document.docx")));
					XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
				assertThat(template, document.getProperties().getCoreProperties().getTitle(), equalTo(properties.getProperty("document.title")));
				String text = extractor.getText();
				assertThat(template, text, not(containsString("{{")));
				// HTML comments with sample notes are not rendered
				assertThat(template, text, not(containsString("Sample for")));
			}
		}
	}

	@Test
	public void GivenSampleWithRevisions_WhenWrite_ThenWriteRevisionsToo() throws IOException {
		// WHEN
		List<File> report = DocxSamples.write("report", new File(dir, "report"));
		List<File> invoice = DocxSamples.write("invoice", new File(dir, "invoice"));

		// THEN
		assertThat(names(report), equalTo(List.of("document.properties", "document.md", "revisions.md")));
		assertThat(names(invoice), equalTo(List.of("document.properties", "document.md")));
	}

	@Test
	public void GivenExistingSampleFile_WhenWrite_ThenThrowAndWriteNothing() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "document.md").toPath(), "# Mine");

		// WHEN
		IOException exception = assertThrows(IOException.class, () -> DocxSamples.write("invoice", dir));

		// THEN
		assertThat(exception.getMessage(), containsString("is not empty"));
		assertThat(new File(dir, "document.properties").exists(), equalTo(false));
		assertThat(Files.readString(new File(dir, "document.md").toPath()), equalTo("# Mine"));
	}

	@Test
	public void GivenDirectoryWithOtherFiles_WhenWrite_ThenThrowAndWriteNothing() throws IOException {
		// GIVEN
		Files.writeString(new File(dir, "notes.txt").toPath(), "mine");

		// WHEN
		IOException exception = assertThrows(IOException.class, () -> DocxSamples.write("invoice", dir));

		// THEN
		assertThat(exception.getMessage(), containsString("is not empty"));
		assertThat(dir.list(), equalTo(new String[] { "notes.txt" }));
	}

	@Test
	public void GivenEmptyDirectory_WhenWrite_ThenWriteSample() throws IOException {
		// WHEN
		List<File> files = DocxSamples.write("invoice", dir);

		// THEN
		assertThat(names(files), equalTo(List.of("document.properties", "document.md")));
		assertThat(new File(dir, "document.md").isFile(), equalTo(true));
	}

	@Test
	public void GivenUnknownTemplate_WhenWrite_ThenThrow() {
		IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> DocxSamples.write("missing", dir));
		assertThat(exception.getMessage(), containsString("unknown built-in template 'missing'"));
	}

	private static List<String> names(List<File> files) {
		return files.stream().map(File::getName).collect(Collectors.toList());
	}
}
