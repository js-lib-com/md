package com.jslib.md;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThrows;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.stream.Collectors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DocumentSourcesTest {
	private static final List<String> LANGUAGES = List.of("ro", "de");

	private File sourceDir;

	@Before
	public void beforeTest() throws IOException {
		sourceDir = Files.createTempDirectory("DocumentSourcesTest").toFile();
		// created in reverse order to not rely on file system listing order
		for (String name : new String[]{"03-usage_ro.md", "03-usage.md", "02-install_de.md", "02-install_ro.md", "02-install.md", "01-intro_ro.md", "01-intro.md", "revisions.md", "revisions_ro.md", "notes.txt"}) {
			File file = new File(sourceDir, name);
			if (!file.createNewFile()) {
				throw new IOException("Could not create file " + name);
			}
		}
	}

	@After
	@SuppressWarnings("ResultOfMethodCallIgnored")
	public void afterTest() {
		for (File file : Objects.requireNonNull(sourceDir.listFiles())) {
			file.delete();
		}
		sourceDir.delete();
	}

	@Test
	public void GivenFileNames_WhenIsLanguageFileAndDelocalize_ThenMatchLanguageSuffix() {
		// GIVEN
		String translated = "01-intro_ro.md";
		String original = "01-intro.md";

		// WHEN
		boolean translatedIsRo = DocumentSources.isLanguageFile(translated, "ro", LANGUAGES);
		boolean translatedIsDe = DocumentSources.isLanguageFile(translated, "de", LANGUAGES);
		boolean translatedIsDefault = DocumentSources.isLanguageFile(translated, null, LANGUAGES);
		boolean originalIsDefault = DocumentSources.isLanguageFile(original, null, LANGUAGES);
		boolean originalIsRo = DocumentSources.isLanguageFile(original, "ro", LANGUAGES);
		// suffix of a not configured language is part of default language name
		boolean unconfiguredIsDefault = DocumentSources.isLanguageFile("table_fr.md", null, LANGUAGES);

		// THEN
		assertThat(translatedIsRo, equalTo(true));
		assertThat(translatedIsDe, equalTo(false));
		assertThat(translatedIsDefault, equalTo(false));
		assertThat(originalIsDefault, equalTo(true));
		assertThat(originalIsRo, equalTo(false));
		assertThat(unconfiguredIsDefault, equalTo(true));
		assertThat(DocumentSources.delocalize(translated, "ro"), equalTo("01-intro"));
		assertThat(DocumentSources.delocalize(original, null), equalTo("01-intro"));
		assertThat(DocumentSources.delocalize("a_ro_ro.md", "ro"), equalTo("a_ro"));
	}

	@Test
	public void GivenDefaultLanguage_WhenChapters_ThenExcludeTranslationsAndSortByName() throws IOException {
		// GIVEN
		String defaultLanguage = null;

		// WHEN
		List<File> files = DocumentSources.chapters(sourceDir, defaultLanguage, LANGUAGES);

		// THEN
		List<String> names = names(files);
		assertThat(names, contains("01-intro.md", "02-install.md", "03-usage.md"));
	}

	@Test
	public void GivenLanguage_WhenChapters_ThenIncludeOnlyLanguageFilesSortedByName() throws IOException {
		// GIVEN
		String language = "ro";

		// WHEN
		List<File> files = DocumentSources.chapters(sourceDir, language, LANGUAGES);

		// THEN
		List<String> names = names(files);
		assertThat(names, contains("01-intro_ro.md", "02-install_ro.md", "03-usage_ro.md"));
	}

	@Test
	public void GivenNumericPrefixesWithoutPadding_WhenChapters_ThenNaturalOrder() throws IOException {
		// GIVEN
		for (String name : new String[]{"10-appendix.md", "4-faq.md"}) {
			if (!new File(sourceDir, name).createNewFile()) {
				throw new IOException("Could not create file " + name);
			}
		}

		// WHEN
		List<File> files = DocumentSources.chapters(sourceDir, null, LANGUAGES);

		// THEN
		assertThat(names(files), contains("01-intro.md", "02-install.md", "03-usage.md", "4-faq.md", "10-appendix.md"));
	}

	@Test
	public void GivenMissingDirectory_WhenChapters_ThenThrow() {
		// GIVEN
		File missingDirectory = new File(sourceDir, "missing");

		// WHEN
		IOException exception = assertThrows(IOException.class, () -> DocumentSources.chapters(missingDirectory, null, LANGUAGES));

		// THEN
		assertThat(exception.getMessage(), notNullValue());
	}

	@Test
	public void GivenFileNamesAndLanguage_WhenLocalize_ThenInsertLanguageBeforeExtension() {
		assertThat(DocumentSources.localize("document.md", "ro"), equalTo("document_ro.md"));
		assertThat(DocumentSources.localize("document.properties", "ro"), equalTo("document_ro.properties"));
		assertThat(DocumentSources.localize("README", "ro"), equalTo("README_ro"));
		assertThat(DocumentSources.localize("document.md", null), equalTo("document.md"));
		assertThat(DocumentSources.localize(new File("work.v1/revisions.md"), "ro"), equalTo(new File("work.v1/revisions_ro.md")));
	}

	@Test
	public void GivenTranslatedRevisionsOnly_WhenResolveLanguageSources_ThenFallBackToDefaultLanguageFiles() throws IOException {
		// GIVEN
		DocumentSources sources = new DocumentSources(sourceDir, ProjectProperties.empty(), "ro");

		// WHEN
		File revisions = sources.revisions();
		File documentProperties = sources.documentProperties();
		List<File> markdownSources = sources.markdownSources();

		// THEN
		assertThat(revisions.getName(), equalTo("revisions_ro.md"));
		assertThat(documentProperties.getName(), equalTo("document.properties"));
		// no document_ro.md, so translated markdown files from document directory are merged
		assertThat(names(markdownSources), contains("01-intro_ro.md", "02-install_ro.md", "03-usage_ro.md"));
	}

	@Test
	public void GivenSourceDir_WhenTranslationSources_ThenListChaptersRevisionsAndDocumentProperties() throws IOException {
		// GIVEN
		Properties properties = new Properties();
		properties.setProperty("source.dir", ".");
		properties.setProperty("languages", "ro, de");
		DocumentSources sources = new DocumentSources(sourceDir, new ProjectProperties(properties));

		// WHEN
		List<File> files = sources.translationSources();

		// THEN
		assertThat(names(files), contains("01-intro.md", "02-install.md", "03-usage.md", "revisions.md", "document.properties"));
	}

	@Test
	public void GivenSourceFiles_WhenMarkdownSources_ThenListedOrder() throws IOException {
		// GIVEN
		Properties properties = new Properties();
		properties.setProperty("source.files", "03-usage.md, 01-intro.md");
		DocumentSources sources = new DocumentSources(sourceDir, new ProjectProperties(properties));

		// WHEN
		List<File> files = sources.markdownSources();

		// THEN
		assertThat(names(files), contains("03-usage.md", "01-intro.md"));
		assertThat(files.get(0).getParentFile(), equalTo(sourceDir));
	}

	@Test
	public void GivenSourceFilesAndLanguage_WhenMarkdownSources_ThenLocalizedListedOrder() throws IOException {
		// GIVEN
		Properties properties = new Properties();
		properties.setProperty("source.files", "03-usage.md,01-intro.md");
		properties.setProperty("languages", "ro, de");
		DocumentSources sources = new DocumentSources(sourceDir, new ProjectProperties(properties), "ro");

		// WHEN
		List<File> files = sources.markdownSources();

		// THEN
		assertThat(names(files), contains("03-usage_ro.md", "01-intro_ro.md"));
	}

	@Test
	public void GivenSourceFilesAndSourceDir_WhenMarkdownSources_ThenResolveAgainstSourceDir() throws IOException {
		// GIVEN
		Properties properties = new Properties();
		properties.setProperty("source.dir", "chapters");
		properties.setProperty("source.files", "intro.md");
		DocumentSources sources = new DocumentSources(sourceDir, new ProjectProperties(properties));

		// WHEN
		List<File> files = sources.markdownSources();

		// THEN
		assertThat(files, contains(new File(new File(sourceDir, "chapters"), "intro.md")));
	}

	@Test
	public void GivenSourceFiles_WhenUnlistedSources_ThenReturnChaptersNotListed() throws IOException {
		// GIVEN
		Properties properties = new Properties();
		properties.setProperty("source.files", "./03-usage.md, 01-intro.md");
		properties.setProperty("languages", "ro, de");
		DocumentSources sources = new DocumentSources(sourceDir, new ProjectProperties(properties));
		DocumentSources roSources = new DocumentSources(sourceDir, new ProjectProperties(properties), "ro");

		// WHEN
		List<File> unlisted = sources.unlistedSources();
		List<File> roUnlisted = roSources.unlistedSources();

		// THEN
		assertThat(names(unlisted), contains("02-install.md"));
		assertThat(names(roUnlisted), contains("02-install_ro.md"));
	}

	@Test
	public void GivenNoSourceFiles_WhenUnlistedSources_ThenEmpty() throws IOException {
		// GIVEN
		Properties properties = new Properties();
		properties.setProperty("source.dir", ".");
		DocumentSources sources = new DocumentSources(sourceDir, new ProjectProperties(properties));

		// WHEN
		List<File> unlisted = sources.unlistedSources();

		// THEN
		assertThat(unlisted, empty());
	}

	@Test
	public void GivenNoDocumentFile_WhenMarkdownSources_ThenMergeDocumentDirectoryFiles() throws IOException {
		// GIVEN
		Properties properties = new Properties();
		properties.setProperty("languages", "ro, de");
		DocumentSources sources = new DocumentSources(sourceDir, new ProjectProperties(properties));
		DocumentSources deSources = new DocumentSources(sourceDir, new ProjectProperties(properties), "de");

		// WHEN
		List<File> files = sources.markdownSources();
		List<File> deFiles = deSources.markdownSources();

		// THEN
		assertThat(names(files), contains("01-intro.md", "02-install.md", "03-usage.md"));
		assertThat(names(deFiles), contains("02-install_de.md"));
	}

	@Test
	public void GivenDocumentFile_WhenMarkdownSources_ThenDocumentFileOnly() throws IOException {
		// GIVEN
		if (!new File(sourceDir, "document.md").createNewFile()) {
			throw new IOException("Could not create document file");
		}
		DocumentSources sources = new DocumentSources(sourceDir, ProjectProperties.empty());

		// WHEN
		List<File> files = sources.markdownSources();

		// THEN
		assertThat(names(files), contains("document.md"));
	}

	private static List<String> names(List<File> files) {
		return files.stream().map(File::getName).collect(Collectors.toList());
	}
}
