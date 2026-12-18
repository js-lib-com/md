package com.jslib.md.docx.template;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.jslib.md.DocumentSources;

/**
 * Sample documents of built-in templates: document properties, with every variable the template uses, document sources
 * with the content the template expects, e.g. line items tables, and revisions, if the template has a revisions table.
 * Samples are class path resources, <code>samples/&lt;template&gt;/</code>, next to the built-in templates.
 */
public final class DocxSamples {
	private static final String SAMPLES_DIR = "/samples/";

	/** Sample files, in writing order; only document properties and document sources are mandatory. */
	public static final List<String> FILES = List.of(DocumentSources.DOCUMENT_PROPERTIES, DocumentSources.DOCUMENT, DocumentSources.REVISIONS);

	private DocxSamples() {
	}

	/**
	 * Write the sample of a built-in template to a directory, created if missing, and return the written files. The
	 * directory must be missing or empty, so that sample files are never mixed with, or overwrite, existing files.
	 *
	 * @throws IllegalArgumentException if template is not a built-in template.
	 * @throws IOException if directory exists and is not empty, or writing fails.
	 */
	public static List<File> write(String template, File dir) throws IOException {
		Map<String, byte[]> files = files(template);
		String[] entries = dir.list();
		if (entries != null && entries.length > 0) {
			Path path = dir.getAbsoluteFile().toPath().normalize();
			throw new IOException("directory '" + path + "' is not empty; write the sample to an empty or new directory");
		}
		Files.createDirectories(dir.toPath());
		List<File> written = new ArrayList<>();
		for (Map.Entry<String, byte[]> entry : files.entrySet()) {
			File file = new File(dir, entry.getKey());
			Files.write(file.toPath(), entry.getValue());
			written.add(file);
		}
		return written;
	}

	/** Sample file contents by file name, in {@link #FILES} order. */
	static Map<String, byte[]> files(String template) throws IOException {
		if (!DocxTemplate.builtInTemplates().containsKey(template)) {
			throw new IllegalArgumentException("unknown built-in template '" + template + "'; 'mdt docx --list-templates' lists them");
		}
		Map<String, byte[]> files = new LinkedHashMap<>();
		for (String name : FILES) {
			try (InputStream stream = DocxSamples.class.getResourceAsStream(SAMPLES_DIR + template + '/' + name)) {
				if (stream != null) {
					files.put(name, stream.readAllBytes());
				}
			}
		}
		if (!files.containsKey(DocumentSources.DOCUMENT_PROPERTIES) || !files.containsKey(DocumentSources.DOCUMENT)) {
			throw new FileNotFoundException("missing sample of built-in template " + template);
		}
		return files;
	}
}
