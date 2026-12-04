package com.jslib.md;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;
import java.util.Properties;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class InstallationDefaultsTest {
	private File documentDir;

	@Before
	public void beforeTest() throws IOException {
		documentDir = Files.createTempDirectory("InstallationDefaultsTest").toFile();
	}

	@After
	@SuppressWarnings("ResultOfMethodCallIgnored")
	public void afterTest() {
		for (File file : Objects.requireNonNull(documentDir.listFiles())) {
			file.delete();
		}
		documentDir.delete();
	}

	@Test
	public void GivenMissingResource_WhenLoad_ThenEmpty() {
		assertThat(InstallationDefaults.load(null).isEmpty(), equalTo(true));
	}

	@Test
	public void GivenUtf8Resource_WhenLoad_ThenReadProperties() {
		// GIVEN
		String content = "languages=ro\nOPENAI_BASE_URL=http://jarvis.local/v1\ncompany=Iași\n";

		// WHEN
		Properties defaults = InstallationDefaults.load(new ByteArrayInputStream(content.getBytes(UTF_8)));

		// THEN
		assertThat(defaults.getProperty("languages"), equalTo("ro"));
		assertThat(defaults.getProperty("OPENAI_BASE_URL"), equalTo("http://jarvis.local/v1"));
		assertThat(defaults.getProperty("company"), equalTo("Iași"));
	}

	@Test
	public void GivenNoResourceOnTestClassPath_WhenGet_ThenEmpty() {
		assertThat(InstallationDefaults.get().isEmpty(), equalTo(true));
	}

	@Test
	public void GivenDefaultsAndNoProjectProperties_WhenLoadProjectProperties_ThenUseDefaults() throws IOException {
		// GIVEN
		Properties defaults = new Properties();
		defaults.setProperty("languages", "ro");
		defaults.setProperty("table.auto.fit", "false");

		// WHEN
		ProjectProperties properties = ProjectProperties.load(documentDir, defaults);

		// THEN
		assertThat(properties.languages, contains("ro"));
		assertThat(properties.tableAutoFit, equalTo(false));
		assertThat(properties.fileName, equalTo("document"));
	}

	@Test
	public void GivenDefaultsAndProjectProperties_WhenLoadProjectProperties_ThenProjectPropertiesWin() throws IOException {
		// GIVEN
		Properties defaults = new Properties();
		defaults.setProperty("languages", "ro");
		defaults.setProperty("file.name", "manual");
		Files.writeString(new File(documentDir, "document.properties").toPath(), "languages=de, fr\n");

		// WHEN
		ProjectProperties properties = ProjectProperties.load(documentDir, defaults);

		// THEN
		assertThat(properties.languages, contains("de", "fr"));
		assertThat(properties.fileName, equalTo("manual"));
		assertThat(defaults.getProperty("languages"), equalTo("ro"));
	}

	@Test
	public void GivenEmptyProjectProperty_WhenLoadProjectProperties_ThenOverrideDefault() throws IOException {
		// GIVEN
		Properties defaults = new Properties();
		defaults.setProperty("languages", "ro");
		Files.writeString(new File(documentDir, "document.properties").toPath(), "languages=\n");

		// WHEN
		ProjectProperties properties = ProjectProperties.load(documentDir, defaults);

		// THEN
		assertThat(properties.languages, empty());
	}

	@Test
	public void GivenNoDefaults_WhenLoadProjectProperties_ThenNoLanguages() throws IOException {
		// WHEN
		ProjectProperties properties = ProjectProperties.load(documentDir, new Properties());

		// THEN
		assertThat(properties.languages, empty());
		assertThat(properties.sourceDir, nullValue());
	}
}
