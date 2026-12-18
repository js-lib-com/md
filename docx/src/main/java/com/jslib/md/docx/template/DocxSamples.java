package com.jslib.md.docx.template;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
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
	 * Write the sample of a built-in template to a directory, created if missing, and return the written files. Existing
	 * files are never overwritten: nothing is written if any sample file already exists.
	 *
	 * @throws IllegalArgumentException if template is not a built-in template.
	 * @throws IOException if a sample file already exists in directory or writing fails.
	 */
	public static List<File> write(String template, File dir) throws IOException {
		Map<String, byte[]> files = files(template);
		for (String name : files.keySet()) {
			File file = new File(dir, name);
			if (file.exists()) {
				throw new IOException("file '" + file + "' already exists; write the sample to a new directory");
			}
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
