package com.jslib.md;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.LoggerFactory;

/**
 * Project properties, i.e. generation settings, loaded from optional <code>document.properties</code> file from
 * document directory, on top of {@link InstallationDefaults}. Document properties file holds both project properties,
 * see {@link #NAMES}, and document properties, i.e. template variables, e.g. <code>document.title</code>. Project
 * properties are read only from default language file, never from translations, and are not translated, see
 * {@link #strip(String)}. Properties are shared by all commands; a command ignores properties it does not use.
 * Properties set neither by document nor by installation have built-in default values, while invalid values are
 * rejected with {@link IllegalArgumentException}. A project property set to an empty value overrides installation
 * default, e.g. <code>language=</code> disables translations.
 */
public final class ProjectProperties {
	/** Project property names; other document properties are template variables. */
	public static final Set<String> NAMES = Set.of("source.dir", "source.files", "language", "file.name", "image.shadow", "link.enabled", "table.auto.fit",
			"table.column.min.width", "xlsx.table.width", "docx.template");
	/** Project properties file used before project properties were merged into document properties; no longer read. */
	static final String LEGACY_PROPERTIES = "project.properties";

	/** Property key at logical line start: leading white spaces and key up to separator, white space or line end. */
	private static final Pattern KEY = Pattern.compile("^\\s*([^=:\\s]+)");
	/** Physical line content, group 1, and its line terminator, group 2, empty for last line without terminator. */
	private static final Pattern LINE = Pattern.compile("(.*)(\\R|$)");

	/** Load project properties from document directory, on top of installation defaults. */
	public static ProjectProperties load(File documentDir) throws IOException {
		return load(documentDir, InstallationDefaults.get());
	}

	/**
	 * Load project properties from default language document properties of document directory, on top of given
	 * defaults; document properties that are not project properties are ignored.
	 */
	public static ProjectProperties load(File documentDir, Properties defaults) throws IOException {
		File legacyFile = new File(documentDir, LEGACY_PROPERTIES);
		if (legacyFile.isFile()) {
			// logger is created on use, not as static field, so that it is not created before command line configures logging
			LoggerFactory.getLogger(ProjectProperties.class).warn("Legacy {} is ignored; move its properties to {}.", legacyFile,
					DocumentSources.DOCUMENT_PROPERTIES);
		}
		Properties properties = new Properties();
		properties.putAll(defaults);
		PropertiesFile.loadOptional(new File(documentDir, DocumentSources.DOCUMENT_PROPERTIES)).forEach((name, value) -> {
			if (NAMES.contains(name)) {
				properties.put(name, value);
			}
		});
		return new ProjectProperties(properties);
	}

	/**
	 * Properties file text without project properties, so that only document properties are translated. Comments, blank
	 * lines and other properties are kept as they are; a project property is removed with its continuation lines, e.g.
	 * a <code>source.files</code> list with backslash at line end.
	 */
	public static String strip(String text) {
		StringBuilder builder = new StringBuilder();
		boolean continuation = false;
		boolean skip = false;
		Matcher lines = LINE.matcher(text);
		while (lines.find()) {
			String line = lines.group(1);
			if (line.isEmpty() && lines.group(2).isEmpty()) {
				// empty match at text end
				break;
			}
			if (!continuation) {
				String stripped = line.stripLeading();
				boolean comment = stripped.startsWith("#") || stripped.startsWith("!");
				Matcher key = KEY.matcher(line);
				skip = !comment && key.find() && NAMES.contains(key.group(1));
				// comment lines have no continuation
				continuation = !comment && continues(line);
			} else {
				continuation = continues(line);
			}
			if (!skip) {
				builder.append(lines.group());
			}
		}
		return builder.toString();
	}

	/** True if logical line continues on next line, i.e. line ends with an odd number of backslashes. */
	private static boolean continues(String line) {
		int backslashes = 0;
		for (int i = line.length() - 1; i >= 0 && line.charAt(i) == '\\'; --i) {
			++backslashes;
		}
		return backslashes % 2 == 1;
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
	 * Translation languages, e.g. ro, de; empty if not set, in which case document is not translated. Used by docx, xlsx
	 * and translate.
	 */
	public final List<String> languages;
	/** Generated file name, without extension. */
	public final String fileName;
	/** Add shadow to images. Used by docx. */
	public final boolean imageShadow;
	/** Style links as hyperlinks. Used by docx. */
	public final boolean linkEnabled;
	/** Compute table columns width so that table height, with text wrapped in columns, is minimal; default true. */
	public final boolean tableAutoFit;
	/** Minimal table column width, in percent, used when table auto-fit is enabled. */
	public final int tableColumnMinWidth;
	/** Total table width, in characters, shared by columns when table auto-fit is enabled. Used by xlsx. */
	public final int xlsxTableWidth;
	/**
	 * DOCX template, either a template name, e.g. <code>report</code>, or a <code>.docx</code> file path relative to
	 * document directory; null for built-in default template. Used by docx.
	 */
	public final String docxTemplate;

	public ProjectProperties(Properties properties) {
		this.sourceDir = properties.getProperty("source.dir");
		this.sourceFiles = list(properties.getProperty("source.files"));
		this.languages = list(properties.getProperty("language"));
		this.fileName = properties.getProperty("file.name", "document");
		this.imageShadow = Boolean.parseBoolean(properties.getProperty("image.shadow"));
		this.linkEnabled = Boolean.parseBoolean(properties.getProperty("link.enabled"));
		this.tableAutoFit = Boolean.parseBoolean(properties.getProperty("table.auto.fit", "true"));
		this.tableColumnMinWidth = integer(properties, "table.column.min.width", 10, 0, 100);
		this.xlsxTableWidth = integer(properties, "xlsx.table.width", 100, 10, 2000);
		String docxTemplate = properties.getProperty("docx.template");
		this.docxTemplate = docxTemplate == null || docxTemplate.isBlank() ? null : docxTemplate.strip();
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
				throw new IllegalArgumentException(String.format("Language %s is not in language project property%s.", language,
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
