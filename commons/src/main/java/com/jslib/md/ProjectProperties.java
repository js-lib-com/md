package com.jslib.md;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Properties;

/**
 * Project properties, loaded from optional <code>project.properties</code> file from document directory, on top of
 * {@link InstallationDefaults}. Properties are shared by all commands; a command ignores properties it does not use.
 * Properties set neither by project nor by installation have built-in default values, while invalid values are
 * rejected with {@link IllegalArgumentException}. A project property set to an empty value overrides installation
 * default, e.g. <code>languages=</code> disables translations.
 */
public final class ProjectProperties {
	public static final String FILE_NAME = "project.properties";

	/** Load project properties from document directory, on top of installation defaults. */
	public static ProjectProperties load(File documentDir) throws IOException {
		return load(documentDir, InstallationDefaults.get());
	}

	/** Load project properties from document directory, on top of given defaults. */
	public static ProjectProperties load(File documentDir, Properties defaults) throws IOException {
		Properties properties = new Properties();
		properties.putAll(defaults);
		properties.putAll(PropertiesFile.loadOptional(new File(documentDir, FILE_NAME)));
		return new ProjectProperties(properties);
	}

	public static ProjectProperties empty() {
		return new ProjectProperties(new Properties());
	}

	/** Directory with markdown sources, relative to document directory, or null if not set. */
	public final String sourceDir;
	/**
	 * Markdown source files, in merge order, relative to source directory; empty if not set, in which case all markdown
	 * files from source directory are merged in file name order. Names are for default language; translations are
	 * resolved by language suffix.
	 */
	public final List<String> sourceFiles;
	/**
	 * Translation languages, e.g. ro, de; empty if not set, in which case document is not translated. Used by docx and
	 * translate.
	 */
	public final List<String> languages;
	/** Generated file name, without extension. */
	public final String fileName;
	/** Add shadow to images. Used by docx. */
	public final boolean imageShadow;
	/** Style links as hyperlinks. Used by docx. */
	public final boolean linkEnabled;
	/** Compute table columns width from the quantity of text in every column; default true. */
	public final boolean tableAutoFit;
	/** Minimal table column width, in percent, used when table auto-fit is enabled. */
	public final int tableColumnMinWidth;
	/** Percent of cells, from each end of sorted cell lengths, ignored when computing table column width. */
	public final int tableColumnOutliers;
	/** Total table width, in characters, shared by columns when table auto-fit is enabled. Used by xlsx. */
	public final int xlsxTableWidth;

	public ProjectProperties(Properties properties) {
		this.sourceDir = properties.getProperty("source.dir");
		this.sourceFiles = list(properties.getProperty("source.files"));
		this.languages = list(properties.getProperty("languages"));
		this.fileName = properties.getProperty("file.name", "document");
		this.imageShadow = Boolean.parseBoolean(properties.getProperty("image.shadow"));
		this.linkEnabled = Boolean.parseBoolean(properties.getProperty("link.enabled"));
		this.tableAutoFit = Boolean.parseBoolean(properties.getProperty("table.auto.fit", "true"));
		this.tableColumnMinWidth = integer(properties, "table.column.min.width", 10, 0, 100);
		this.tableColumnOutliers = integer(properties, "table.column.outliers", 20, 0, 50);
		this.xlsxTableWidth = integer(properties, "xlsx.table.width", 100, 10, 2000);
	}

	/**
	 * Translation languages a command works on: all configured languages if none is requested, otherwise requested
	 * languages, in requested order. A requested language must be configured since configured languages are needed to
	 * tell translations apart from default language sources, e.g. <code>01-intro_ro.md</code> from
	 * <code>01-intro.md</code>.
	 *
	 * @param requested requested languages, e.g. from command line, empty for all configured languages.
	 * @throws IllegalArgumentException if a requested language is not configured.
	 */
	public List<String> languages(List<String> requested) {
		if (requested.isEmpty()) {
			return languages;
		}
		for (String language : requested) {
			if (!languages.contains(language)) {
				throw new IllegalArgumentException(String.format("Language %s is not in languages project property%s.", language,
						languages.isEmpty() ? "" : ": " + String.join(", ", languages)));
			}
		}
		return requested;
	}

	private static List<String> list(String value) {
		if (value == null || value.isBlank()) {
			return List.of();
		}
		return List.of(value.strip().split("\\s*,\\s*"));
	}

	private static int integer(Properties properties, String name, int defaultValue, int min, int max) {
		String value = properties.getProperty(name);
		if (value == null) {
			return defaultValue;
		}
		try {
			int number = Integer.parseInt(value.strip());
			if (number >= min && number <= max) {
				return number;
			}
		} catch (NumberFormatException e) {
			// fall through invalid property exception
		}
		throw new IllegalArgumentException(String.format("Invalid project property %s=%s. Expected integer from %d to %d.", name, value, min, max));
	}
}
