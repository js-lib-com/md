package com.jslib.md.docx.template;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.jslib.md.docx.xml.Wml;

/**
 * DOCX template with {{variable}} placeholders replaced by document properties. Template archive is processed in memory:
 * XML parts have variables injected, with values XML escaped, while all other parts are copied unchanged. A variable
 * without value, i.e. missing or blank property, is replaced by empty text. Moreover, a WordprocessingML text element
 * with a variable without value is emptied, together with its static text, so that a label like
 * <code>Version {{document.version}}</code> is not displayed without value.
 * <p>
 * Word may split a variable typed in a document over several runs, e.g. because of spell checking or editing session
 * marks; before injection, a variable split over text elements of the same paragraph is moved into the text element
 * holding its start, so that it gets formatting of its first character.
 * <p>
 * Template is selected by name or by file path, see {@link #open(String, File)}. Named templates are class path
 * resources <code>/templates/&lt;name&gt;.docx</code>, so that a template from installation <code>conf/templates</code>
 * directory, first on class path, takes precedence over built-in templates with the same name.
 */
public class DocxTemplate {
	private static final Logger log = LoggerFactory.getLogger(DocxTemplate.class);

	/** Name of built-in template, used when no template is configured. */
	public static final String DEFAULT_NAME = "default";
	private static final String TEMPLATES_DIR = "/templates/";
	private static final Pattern TEMPLATE_NAME = Pattern.compile("[A-Za-z0-9_-]+");
	/** Built-in templates index, with template names and descriptions; beside built-in templates directory. */
	private static final String BUILT_IN_INDEX = "/docx-templates.properties";

	/** Variable with name; name excludes markup so that a variable never spans XML elements. */
	private static final Pattern VARIABLE = Pattern.compile("\\{\\{([^{}<>]+)}}");
	/** WordprocessingML text element, with start tag, text content and end tag groups. */
	private static final Pattern TEXT_ELEMENT = Pattern.compile("(<w:t(?:\\s[^>]*)?>)([^<]*)(</w:t>)");
	/** Paragraph start or end tag; text elements separated by a paragraph boundary belong to different paragraphs. */
	private static final Pattern PARAGRAPH_BOUNDARY = Pattern.compile("</?w:p[\\s>/]");

	private final byte[] document;

	/** Built-in default template with variables injected from properties. */
	public DocxTemplate(Properties properties) throws IOException {
		this(DEFAULT_NAME, null, properties);
	}

	/**
	 * Template selected by name or file path, see {@link #open(String, File)}, with variables injected from properties.
	 */
	public DocxTemplate(String template, File documentDir, Properties properties) throws IOException {
		try (InputStream stream = open(template, documentDir)) {
			this.document = process(stream, properties);
		}
	}

	/**
	 * Open template stream. Template is either a file path, if it contains a path separator or has <code>.docx</code>
	 * extension, relative to document directory, or a template name, resolved to class path resource
	 * <code>/templates/&lt;name&gt;.docx</code>. Null or blank template selects {@link #DEFAULT_NAME}.
	 *
	 * @throws IllegalArgumentException if template name is not valid.
	 * @throws FileNotFoundException if template file or named template is missing.
	 */
	static InputStream open(String template, File documentDir) throws IOException {
		if (template == null || template.isBlank()) {
			template = DEFAULT_NAME;
		}
		template = template.strip();
		if (isPath(template)) {
			File file = new File(template);
			if (!file.isAbsolute() && documentDir != null) {
				file = new File(documentDir, template);
			}
			if (!file.isFile()) {
				throw new FileNotFoundException("Missing DOCX template file " + file);
			}
			log.debug("Use template file {}", file);
			return new FileInputStream(file);
		}
		if (!TEMPLATE_NAME.matcher(template).matches()) {
			throw new IllegalArgumentException(String.format("Invalid DOCX template name '%s'. Expected letters, digits, '-' and '_', or a .docx file path.", template));
		}
		String resource = TEMPLATES_DIR + template + ".docx";
		InputStream stream = DocxTemplate.class.getResourceAsStream(resource);
		if (stream == null) {
			throw new FileNotFoundException(String.format("Missing DOCX template '%s'. Named templates are conf/templates/%s.docx files from installation directory.", template, template));
		}
		log.debug("Use template {} from {}", template, DocxTemplate.class.getResource(resource));
		return stream;
	}

	/** Built-in template descriptions by template name, sorted by name. */
	public static SortedMap<String, String> builtInTemplates() throws IOException {
		try (InputStream stream = DocxTemplate.class.getResourceAsStream(BUILT_IN_INDEX)) {
			if (stream == null) {
				throw new IOException("Missing built-in templates index " + BUILT_IN_INDEX);
			}
			Properties index = new Properties();
			try (Reader reader = new InputStreamReader(stream, UTF_8)) {
				index.load(reader);
			}
			SortedMap<String, String> templates = new TreeMap<>();
			index.forEach((name, description) -> templates.put(name.toString(), description.toString()));
			return templates;
		}
	}

	/**
	 * User defined template files by template name, sorted by name: <code>&lt;name&gt;.docx</code> files from class path
	 * <code>templates</code> directories, that is, installation <code>conf/templates</code>, except built-in templates
	 * directory. A name found in several directories is resolved to the first one, as template selection does. Files
	 * whose name is not a valid template name are ignored, since they cannot be selected by name.
	 */
	public static SortedMap<String, File> userTemplates() throws IOException {
		File builtInDir = builtInTemplatesDir();
		SortedMap<String, File> templates = new TreeMap<>();
		Enumeration<URL> urls = DocxTemplate.class.getClassLoader().getResources(TEMPLATES_DIR.substring(1, TEMPLATES_DIR.length() - 1));
		for (URL url : Collections.list(urls)) {
			File dir = file(url);
			if (dir == null || !dir.isDirectory() || dir.equals(builtInDir)) {
				continue;
			}
			File[] files = dir.listFiles((parent, name) -> name.toLowerCase(Locale.ROOT).endsWith(".docx"));
			for (File file : files != null ? files : new File[0]) {
				String name = file.getName().substring(0, file.getName().length() - ".docx".length());
				if (!TEMPLATE_NAME.matcher(name).matches()) {
					log.warn("Ignore template file {}: invalid template name. Expected letters, digits, '-' and '_'.", file);
					continue;
				}
				templates.putIfAbsent(name, file);
			}
		}
		return templates;
	}

	/**
	 * Variable names used by a built-in template, sorted. Read from the built-in template itself, beside built-in
	 * templates index, even if a user defined template with the same name replaces it.
	 *
	 * @throws IllegalArgumentException if template name is not valid.
	 * @throws FileNotFoundException if there is no built-in template with this name.
	 */
	public static SortedSet<String> builtInVariables(String name) throws IOException {
		if (!TEMPLATE_NAME.matcher(name).matches()) {
			throw new IllegalArgumentException("Invalid DOCX template name " + name);
		}
		URL index = DocxTemplate.class.getResource(BUILT_IN_INDEX);
		if (index == null) {
			throw new IOException("Missing built-in templates index " + BUILT_IN_INDEX);
		}
		// built-in templates directory is beside index, inside the same jar or classes directory
		String base = index.toString().substring(0, index.toString().length() - BUILT_IN_INDEX.length() + 1);
		URL template = URI.create(base + TEMPLATES_DIR.substring(1) + name + ".docx").toURL();
		try (InputStream stream = template.openStream()) {
			return variables(stream);
		}
	}

	/**
	 * Variable names used by template, sorted: variables from every XML part, including headers, footers and document
	 * properties, with variables split by Word over runs of a paragraph merged first, as for injection.
	 */
	public static SortedSet<String> variables(InputStream templateStream) throws IOException {
		SortedSet<String> variables = new TreeSet<>();
		try (ZipInputStream zipInput = new ZipInputStream(templateStream)) {
			ZipEntry entry;
			while ((entry = zipInput.getNextEntry()) != null) {
				if (isXml(entry.getName())) {
					Matcher matcher = VARIABLE.matcher(mergeSplitVariables(new String(zipInput.readAllBytes(), UTF_8)));
					while (matcher.find()) {
						variables.add(matcher.group(1));
					}
				}
			}
		}
		return variables;
	}

	/** Built-in templates directory if built-in templates are files, e.g. while testing, otherwise null. */
	private static File builtInTemplatesDir() {
		File index = file(DocxTemplate.class.getResource(BUILT_IN_INDEX));
		return index != null ? new File(index.getParentFile(), TEMPLATES_DIR.substring(1, TEMPLATES_DIR.length() - 1)) : null;
	}

	/** File from file URL, null for other URLs, e.g. jar entries. */
	private static File file(URL url) {
		if (url == null || !"file".equals(url.getProtocol())) {
			return null;
		}
		try {
			return new File(url.toURI()).getAbsoluteFile();
		} catch (URISyntaxException | IllegalArgumentException e) {
			return null;
		}
	}

	private static boolean isPath(String template) {
		return template.indexOf('/') >= 0 || template.indexOf('\\') >= 0 || template.toLowerCase(Locale.ROOT).endsWith(".docx");
	}

	DocxTemplate(InputStream templateStream, Properties properties) throws IOException {
		this.document = process(templateStream, properties);
	}

	private static byte[] process(InputStream templateStream, Properties properties) throws IOException {
		if (templateStream == null) {
			throw new IOException("Missing DOCX template stream.");
		}
		Set<String> missingVariables = new TreeSet<>();
		ByteArrayOutputStream buffer = new ByteArrayOutputStream();
		try (ZipInputStream zipInput = new ZipInputStream(templateStream); ZipOutputStream zipOutput = new ZipOutputStream(buffer)) {
			ZipEntry entry;
			while ((entry = zipInput.getNextEntry()) != null) {
				log.debug("Process template entry: {}", entry.getName());
				byte[] bytes = zipInput.readAllBytes();
				if (isXml(entry.getName())) {
					bytes = inject(new String(bytes, UTF_8), properties, missingVariables).getBytes(UTF_8);
				}
				zipOutput.putNextEntry(new ZipEntry(entry.getName()));
				zipOutput.write(bytes);
				zipOutput.closeEntry();
			}
		}
		if (!missingVariables.isEmpty()) {
			log.warn("Missing values for template variables, left empty: {}", String.join(", ", missingVariables));
		}
		return buffer.toByteArray();
	}

	public InputStream getInputStream() {
		return new ByteArrayInputStream(document);
	}

	static String inject(String xml, Properties properties) {
		return inject(xml, properties, new TreeSet<>());
	}

	/**
	 * Replace variables in XML text; variables without value are replaced by empty text and their names are collected in
	 * missing variables set. Text elements with a variable without value are emptied, static text included.
	 */
	static String inject(String xml, Properties properties, Set<String> missingVariables) {
		xml = mergeSplitVariables(xml);
		return injectVariables(emptyTextsWithMissingVariables(xml, properties, missingVariables), properties, missingVariables);
	}

	/**
	 * Move every variable split over text elements of the same paragraph into the text element holding variable start.
	 * Paragraph text is unchanged; only its distribution over text elements changes. Text elements with unbalanced
	 * variable braces left after merging are logged as malformed variables.
	 */
	static String mergeSplitVariables(String xml) {
		List<TextElement> texts = new ArrayList<>();
		Matcher matcher = TEXT_ELEMENT.matcher(xml);
		while (matcher.find()) {
			texts.add(new TextElement(matcher));
		}
		if (texts.isEmpty()) {
			return xml;
		}

		int paragraphStart = 0;
		for (int i = 1; i < texts.size(); ++i) {
			if (PARAGRAPH_BOUNDARY.matcher(xml).region(texts.get(i - 1).end, texts.get(i).start).find()) {
				mergeParagraph(texts.subList(paragraphStart, i));
				paragraphStart = i;
			}
		}
		mergeParagraph(texts.subList(paragraphStart, texts.size()));

		StringBuilder builder = new StringBuilder();
		int position = 0;
		for (TextElement text : texts) {
			builder.append(xml, position, text.start);
			builder.append(text.changed() ? text.xml() : xml.substring(text.start, text.end));
			position = text.end;
		}
		builder.append(xml, position, xml.length());
		return builder.toString();
	}

	/** Merge variables split over paragraph text elements; text elements are updated in place. */
	private static void mergeParagraph(List<TextElement> texts) {
		StringBuilder paragraph = new StringBuilder();
		for (TextElement text : texts) {
			paragraph.append(text.text);
		}
		// index of text element owning every paragraph character
		int[] owners = new int[paragraph.length()];
		int index = 0;
		for (int i = 0; i < texts.size(); ++i) {
			for (int j = 0; j < texts.get(i).text.length(); ++j) {
				owners[index++] = i;
			}
		}

		boolean split = false;
		Matcher variables = VARIABLE.matcher(paragraph);
		while (variables.find()) {
			int owner = owners[variables.start()];
			for (int i = variables.start(); i < variables.end(); ++i) {
				if (owners[i] != owner) {
					owners[i] = owner;
					split = true;
				}
			}
		}
		if (split) {
			StringBuilder[] builders = new StringBuilder[texts.size()];
			for (int i = 0; i < builders.length; ++i) {
				builders[i] = new StringBuilder();
			}
			for (int i = 0; i < owners.length; ++i) {
				builders[owners[i]].append(paragraph.charAt(i));
			}
			for (int i = 0; i < builders.length; ++i) {
				texts.get(i).newText = builders[i].toString();
			}
			log.debug("Merge split template variables: {}", paragraph);
		}

		String rest = VARIABLE.matcher(paragraph).replaceAll("");
		if (rest.contains("{{") || rest.contains("}}")) {
			log.warn("Malformed template variable in text '{}'. Expected {{name}}.", paragraph);
		}
	}

	/** Empty text elements with at least one variable without value; static text of emptied elements is removed too. */
	private static String emptyTextsWithMissingVariables(String xml, Properties properties, Set<String> missingVariables) {
		Matcher matcher = TEXT_ELEMENT.matcher(xml);
		StringBuilder builder = new StringBuilder();
		while (matcher.find()) {
			Set<String> missing = new TreeSet<>();
			Matcher variables = VARIABLE.matcher(matcher.group(2));
			while (variables.find()) {
				if (value(properties, variables.group(1)) == null) {
					missing.add(variables.group(1));
				}
			}
			String element = matcher.group();
			if (!missing.isEmpty()) {
				log.debug("Empty text element with missing variables {}: {}", missing, element);
				missingVariables.addAll(missing);
				element = matcher.group(1) + matcher.group(3);
			}
			matcher.appendReplacement(builder, Matcher.quoteReplacement(element));
		}
		matcher.appendTail(builder);
		return builder.toString();
	}

	private static String injectVariables(String xml, Properties properties, Set<String> missingVariables) {
		Matcher matcher = VARIABLE.matcher(xml);
		StringBuilder builder = new StringBuilder();
		while (matcher.find()) {
			String name = matcher.group(1);
			String value = value(properties, name);
			if (value == null) {
				missingVariables.add(name);
				value = "";
			}
			log.debug("Replace variable value: {}: {}", name, value);
			matcher.appendReplacement(builder, Matcher.quoteReplacement(Wml.escapeXml(value)));
		}
		matcher.appendTail(builder);
		return builder.toString();
	}

	/** Property value or null if property is missing or blank. */
	private static String value(Properties properties, String name) {
		String value = properties.getProperty(name);
		return value == null || value.isBlank() ? null : value;
	}

	/** WordprocessingML text element found in XML text. */
	private static final class TextElement {
		final int start;
		final int end;
		final String startTag;
		final String text;
		final String endTag;
		/** Text content after merging split variables, null if unchanged. */
		String newText;

		TextElement(Matcher matcher) {
			this.start = matcher.start();
			this.end = matcher.end();
			this.startTag = matcher.group(1);
			this.text = matcher.group(2);
			this.endTag = matcher.group(3);
		}

		boolean changed() {
			return newText != null && !newText.equals(text);
		}

		/** Text element with new text; spaces are preserved since moved text may start or end with spaces. */
		String xml() {
			String tag = startTag.contains("xml:space") ? startTag : "<w:t xml:space=\"preserve\"" + startTag.substring("<w:t".length());
			return tag + newText + endTag;
		}
	}

	private static boolean isXml(String entryName) {
		return entryName.endsWith(".xml") || entryName.endsWith(".rels");
	}
}
