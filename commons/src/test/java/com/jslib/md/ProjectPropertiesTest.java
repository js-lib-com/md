package com.jslib.md;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.Properties;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ProjectPropertiesTest {
	private File documentDir;

	@Before
	public void beforeTest() throws IOException {
		documentDir = Files.createTempDirectory("ProjectPropertiesTest").toFile();
	}

	@After
	public void afterTest() {
		for (File file : documentDir.listFiles()) {
			file.delete();
		}
		documentDir.delete();
	}

	@Test
	public void GivenDocumentProperties_WhenLoad_ThenReadProjectPropertiesOnly() throws IOException {
		// GIVEN
		write("document.properties", "document.title=Manual\nfile.name=manual\nsource.files=01-intro.md, \\\n  02-usage.md\n");

		// WHEN
		ProjectProperties properties = ProjectProperties.load(documentDir, new Properties());

		// THEN
		assertThat(properties.fileName, equalTo("manual"));
		assertThat(properties.sourceFiles, contains("01-intro.md", "02-usage.md"));
	}

	@Test
	public void GivenTranslatedDocumentProperties_WhenLoad_ThenIgnoreTranslation() throws IOException {
		// GIVEN
		write("document.properties", "language=ro\n");
		write("document_ro.properties", "file.name=manual\n");

		// WHEN
		ProjectProperties properties = ProjectProperties.load(documentDir, new Properties());

		// THEN
		assertThat(properties.fileName, equalTo("document"));
		assertThat(properties.languages, contains("ro"));
	}

	@Test
	public void GivenLegacyProjectProperties_WhenLoad_ThenWarnAndIgnoreIt() throws IOException {
		// GIVEN
		write("project.properties", "file.name=manual\nlanguage=ro\n");
		ByteArrayOutputStream err = new ByteArrayOutputStream();
		PrintStream systemErr = System.err;

		// WHEN
		ProjectProperties properties;
		// simple logger writes to current System.err
		System.setErr(new PrintStream(err, true, UTF_8));
		try {
			properties = ProjectProperties.load(documentDir, new Properties());
		} finally {
			System.setErr(systemErr);
		}

		// THEN
		assertThat(properties.fileName, equalTo("document"));
		assertThat(properties.languages, empty());
		assertThat(err.toString(UTF_8), containsString("Legacy " + new File(documentDir, "project.properties") + " is ignored; move its properties to document.properties."));
	}

	@Test
	public void GivenNoLegacyProjectProperties_WhenLoad_ThenDoNotWarn() throws IOException {
		// GIVEN
		write("document.properties", "file.name=manual\n");
		ByteArrayOutputStream err = new ByteArrayOutputStream();
		PrintStream systemErr = System.err;

		// WHEN
		System.setErr(new PrintStream(err, true, UTF_8));
		try {
			ProjectProperties.load(documentDir, new Properties());
		} finally {
			System.setErr(systemErr);
		}

		// THEN
		assertThat(err.toString(UTF_8), not(containsString("project.properties")));
	}

	@Test
	public void GivenProjectAndDocumentProperties_WhenStrip_ThenKeepDocumentPropertiesAndComments() {
		// GIVEN
		String text = "# Manual\ndocument.title=Manual\nlanguage=ro, de\nsource.files=01-intro.md, \\\n  02-usage.md\n\n  file.name : manual\ndocument.author=Team\n";

		// WHEN
		String stripped = ProjectProperties.strip(text);

		// THEN
		assertThat(stripped, equalTo("# Manual\ndocument.title=Manual\n\ndocument.author=Team\n"));
	}

	@Test
	public void GivenContinuedDocumentPropertyAndCrLf_WhenStrip_ThenKeepItWhole() {
		// GIVEN
		String text = "document.subtitle=User \\\r\n  guide\r\nimage.shadow=true\r\nfigure.label=Figure";

		// WHEN
		String stripped = ProjectProperties.strip(text);

		// THEN
		assertThat(stripped, equalTo("document.subtitle=User \\\r\n  guide\r\nfigure.label=Figure"));
	}

	@Test
	public void GivenEscapedBackslashAtLineEnd_WhenStrip_ThenNextLineIsNotContinuation() {
		// GIVEN
		String text = "source.dir=chapters\\\\\ndocument.title=Manual\n";

		// WHEN
		String stripped = ProjectProperties.strip(text);

		// THEN
		assertThat(stripped, equalTo("document.title=Manual\n"));
	}

	private void write(String name, String content) throws IOException {
		Files.writeString(new File(documentDir, name).toPath(), content);
	}
	@Test
	public void GivenDocxTemplate_WhenLoad_ThenDocumentOverridesInstallationDefault() throws IOException {
		// GIVEN
		Properties defaults = new Properties();
		defaults.setProperty("docx.template", "corporate");
		Files.writeString(new File(documentDir, "document.properties").toPath(), "docx.template = report \n", UTF_8);

		// WHEN
		ProjectProperties properties = ProjectProperties.load(documentDir, defaults);
		ProjectProperties installation = new ProjectProperties(defaults);
		ProjectProperties none = ProjectProperties.empty();

		// THEN
		assertThat(properties.docxTemplate, equalTo("report"));
		assertThat(installation.docxTemplate, equalTo("corporate"));
		assertThat(none.docxTemplate, equalTo(null));
	}
}
