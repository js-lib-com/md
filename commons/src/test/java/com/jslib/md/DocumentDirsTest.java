package com.jslib.md;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Tests for {@link DocumentSources#documentDirs(File)}. */
public class DocumentDirsTest {
	private File root;

	@Before
	public void beforeTest() throws IOException {
		root = Files.createTempDirectory("DocumentDirsTest").toFile();
	}

	@After
	public void afterTest() throws IOException {
		try (Stream<Path> paths = Files.walk(root.toPath())) {
			for (Path path : paths.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
				Files.delete(path);
			}
		}
	}

	@Test
	public void GivenNestedDocuments_WhenDocumentDirs_ThenStopAtFirstMarkdownDirectoryInNaturalOrder() throws IOException {
		// GIVEN
		file("10-specs/api/document.md");
		file("10-specs/api/images/old/notes.md"); // inside a document directory, not a document of its own
		file("10-specs/guide/01-intro.md");
		file("2-manuals/install.md");
		file("2-manuals/sub/other.md"); // subdirectory of a document directory
		file("empty/readme.txt");

		// WHEN
		List<File> dirs = DocumentSources.documentDirs(root);

		// THEN
		assertThat(relative(dirs), contains("2-manuals", "10-specs/api", "10-specs/guide"));
	}

	@Test
	public void GivenProjectPropertiesWithSourceDir_WhenDocumentDirs_ThenProjectDirectoryIsDocument() throws IOException {
		// GIVEN
		file("book/project.properties");
		file("book/chapters/01-intro.md");

		// WHEN
		List<File> dirs = DocumentSources.documentDirs(root);

		// THEN
		assertThat(relative(dirs), contains("book"));
	}

	@Test
	public void GivenRootWithMarkdownAndProjectProperties_WhenDocumentDirs_ThenIgnoreRootAndScanSubdirectories() throws IOException {
		// GIVEN
		file("README.md");
		file("CLAUDE.md");
		file("project.properties");
		file("guide/document.md");
		file("specs/api/document.md");

		// WHEN
		List<File> dirs = DocumentSources.documentDirs(root);

		// THEN
		assertThat(relative(dirs), contains("guide", "specs/api"));
	}

	@Test
	public void GivenHiddenDirectoryOrNoMarkdown_WhenDocumentDirs_ThenEmpty() throws IOException {
		// GIVEN
		file(".git/description.md");
		file("assets/logo.png");

		// WHEN
		List<File> dirs = DocumentSources.documentDirs(root);

		// THEN
		assertThat(dirs, empty());
	}

	private void file(String path) throws IOException {
		File file = new File(root, path);
		Files.createDirectories(file.getParentFile().toPath());
		Files.createFile(file.toPath());
	}

	private List<String> relative(List<File> dirs) {
		return dirs.stream().map(dir -> root.toPath().relativize(dir.toPath()).toString().replace(File.separatorChar, '/')).collect(Collectors.toList());
	}
}
