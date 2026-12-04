package com.jslib.md;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;

import java.io.File;
import java.io.IOException;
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
		write("document.properties", "languages=ro\n");
		write("document_ro.properties", "file.name=manual\n");

		// WHEN
		ProjectProperties properties = ProjectProperties.load(documentDir, new Properties());

		// THEN
		assertThat(properties.fileName, equalTo("document"));
		assertThat(properties.languages, contains("ro"));
	}

	@Test
	public void GivenProjectAndDocumentProperties_WhenStrip_ThenKeepDocumentPropertiesAndComments() {
		// GIVEN
		String text = "# Manual\ndocument.title=Manual\nlanguages=ro, de\nsource.files=01-intro.md, \\\n  02-usage.md\n\n  file.name : manual\ndocument.author=Team\n";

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
}
