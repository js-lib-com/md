package com.jslib.md.docx.template;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThrows;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.Before;
import org.junit.Test;

public class DocxTemplateTest {
	private Properties properties;

	@Before
	public void beforeTest() {
		properties = new Properties();
	}

	@Test
	public void GivenDefinedVariable_WhenInject_ThenReplaceWithValue() {
		// GIVEN
		properties.setProperty("document.title", "User Manual");
		String source = "<w:t>{{document.title}}</w:t>";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo("<w:t>User Manual</w:t>"));
	}

	@Test
	public void GivenMissingVariable_WhenInject_ThenReplaceWithEmptyText() {
		// GIVEN
		String source = "<w:t>{{document.title}}</w:t>";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo("<w:t></w:t>"));
	}

	@Test
	public void GivenMissingOrBlankVariableWithLabel_WhenInject_ThenEmptyWholeTextElement() {
		// GIVEN
		properties.setProperty("document.title", "Manual");
		properties.setProperty("document.subtitle", "  ");
		String source = "<w:r><w:t>{{document.title}}</w:t></w:r><w:r><w:t xml:space=\"preserve\">- {{document.subtitle}}</w:t></w:r>"
				+ "<w:p><w:r><w:t>Version {{document.version}}</w:t></w:r></w:p><w:tbl/><w:tab/>";
		Set<String> missingVariables = new TreeSet<>();

		// WHEN
		String xml = DocxTemplate.inject(source, properties, missingVariables);

		// THEN
		assertThat(xml, equalTo("<w:r><w:t>Manual</w:t></w:r><w:r><w:t xml:space=\"preserve\"></w:t></w:r>"
				+ "<w:p><w:r><w:t></w:t></w:r></w:p><w:tbl/><w:tab/>"));
		assertThat(missingVariables, contains("document.subtitle", "document.version"));
	}

	@Test
	public void GivenVariableWithLabel_WhenInject_ThenKeepLabel() {
		// GIVEN
		properties.setProperty("document.version", "1.2");
		String source = "<w:t>Version {{document.version}}</w:t>";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo("<w:t>Version 1.2</w:t>"));
	}

	@Test
	public void GivenMissingVariableOutsideTextElement_WhenInject_ThenReplaceOnlyVariable() {
		// GIVEN
		String source = "<dc:title>Draft {{document.title}}</dc:title>";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo("<dc:title>Draft </dc:title>"));
	}

	@Test
	public void GivenSingleBraces_WhenInject_ThenKeepUnchanged() {
		// GIVEN
		String source = "<ds:datastoreItem ds:itemID=\"{55AF091B-3C7A-41E3-B477-F2FDAA23CFDA}\"/> {x} } {";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo(source));
	}

	@Test
	public void GivenXmlSpecialCharsInValue_WhenInject_ThenEscape() {
		// GIVEN
		properties.setProperty("document.author", "R&D <team> \"$1\"");
		String source = "<w:t>{{document.author}}</w:t>";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo("<w:t>R&amp;D &lt;team&gt; &quot;$1&quot;</w:t>"));
	}

	@Test
	public void GivenNonAsciiValue_WhenInject_ThenPreserve() {
		// GIVEN
		properties.setProperty("document.title", "Manual de utilizare ăâîșț €");
		String source = "{{document.title}}";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo("Manual de utilizare ăâîșț €"));
	}

	@Test
	public void GivenTemplateResource_WhenCreate_ThenInjectVariablesAndPreserveGuids() throws IOException {
		// GIVEN
		properties.setProperty("document.title", "Manual ăâîșț");

		// WHEN
		DocxTemplate template = new DocxTemplate(properties);

		// THEN
		Map<String, String> entries = entries(template.getInputStream());
		assertThat(entries.get("word/document.xml"), containsString("Manual ăâîșț"));
		assertThat(entries.get("word/document.xml"), not(containsString("{{document.title}}")));
		assertThat(entries.get("customXml/itemProps1.xml"), containsString("{55AF091B-3C7A-41E3-B477-F2FDAA23CFDA}"));
	}

	@Test
	public void GivenAllDocumentProperties_WhenCreate_ThenFillDocumentMetadataAndLeaveNoPlaceholders() throws IOException {
		// GIVEN
		for (String name : new String[] { "title", "subtitle", "author", "date", "abstract", "version" }) {
			properties.setProperty("document." + name, "value-" + name);
		}
		properties.setProperty("company.name", "value-company-name");
		properties.setProperty("company.logotype", "value-company-logotype");

		// WHEN
		DocxTemplate template = new DocxTemplate(properties);

		// THEN
		Map<String, String> entries = entries(template.getInputStream());
		assertThat(entries.get("docProps/core.xml"), containsString("<dc:title>value-title</dc:title>"));
		assertThat(entries.get("docProps/core.xml"), containsString("<dc:subject>value-subtitle</dc:subject>"));
		assertThat(entries.get("docProps/core.xml"), containsString("<dc:creator>value-author</dc:creator>"));
		assertThat(entries.get("docProps/app.xml"), containsString("<vt:lpstr>value-title</vt:lpstr>"));
		assertThat(entries.get("customXml/item1.xml"), containsString("<PublishDate>value-date</PublishDate>"));
		assertThat(entries.get("customXml/item1.xml"), containsString("<Abstract>value-abstract</Abstract>"));
		for (Map.Entry<String, String> entry : entries.entrySet()) {
			assertThat(entry.getKey(), entry.getValue(), not(containsString("{{")));
		}
	}

	@Test
	public void GivenVariableSplitOverRuns_WhenInject_ThenMergeIntoFirstRun() {
		// GIVEN
		properties.setProperty("document.version", "1.2");
		String source = "<w:p><w:r><w:t>Version {{document.</w:t></w:r><w:proofErr w:type=\"spellStart\"/>"
				+ "<w:r><w:rPr><w:b/></w:rPr><w:t>version}}</w:t></w:r><w:r><w:t xml:space=\"preserve\"> final</w:t></w:r></w:p>";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo("<w:p><w:r><w:t xml:space=\"preserve\">Version 1.2</w:t></w:r><w:proofErr w:type=\"spellStart\"/>"
				+ "<w:r><w:rPr><w:b/></w:rPr><w:t xml:space=\"preserve\"></w:t></w:r><w:r><w:t xml:space=\"preserve\"> final</w:t></w:r></w:p>"));
	}

	@Test
	public void GivenBracesSplitOverRuns_WhenInject_ThenReplaceVariable() {
		// GIVEN
		properties.setProperty("document.title", "Manual");
		String source = "<w:p><w:r><w:t>{</w:t></w:r><w:r><w:t>{document.title}</w:t></w:r><w:r><w:t>}</w:t></w:r></w:p>";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo("<w:p><w:r><w:t xml:space=\"preserve\">Manual</w:t></w:r><w:r><w:t xml:space=\"preserve\"></w:t></w:r>"
				+ "<w:r><w:t xml:space=\"preserve\"></w:t></w:r></w:p>"));
	}

	@Test
	public void GivenMissingVariableSplitOverRuns_WhenInject_ThenEmptyMergedTextElement() {
		// GIVEN
		String source = "<w:p><w:r><w:t>Version {{document.</w:t></w:r><w:r><w:t>version}}</w:t></w:r><w:r><w:t>, draft</w:t></w:r></w:p>";
		Set<String> missingVariables = new TreeSet<>();

		// WHEN
		String xml = DocxTemplate.inject(source, properties, missingVariables);

		// THEN
		assertThat(xml, equalTo("<w:p><w:r><w:t xml:space=\"preserve\"></w:t></w:r><w:r><w:t xml:space=\"preserve\"></w:t></w:r><w:r><w:t>, draft</w:t></w:r></w:p>"));
		assertThat(missingVariables, contains("document.version"));
	}

	@Test
	public void GivenBracesInDifferentParagraphs_WhenInject_ThenKeepUnchanged() {
		// GIVEN
		String source = "<w:p><w:r><w:t>{{document.</w:t></w:r></w:p><w:p><w:pPr/><w:r><w:t>title}}</w:t></w:r></w:p>";

		// WHEN
		String xml = DocxTemplate.inject(source, properties);

		// THEN
		assertThat(xml, equalTo(source));
	}

	@Test
	public void GivenNoTemplate_WhenOpen_ThenUseBuiltInDefault() throws IOException {
		// GIVEN
		String template = null;

		// WHEN
		Map<String, String> entries = entries(DocxTemplate.open(template, null));

		// THEN
		assertThat(entries.get("word/document.xml"), containsString("{{document.title}}"));
	}

	@Test
	public void GivenTemplateName_WhenOpen_ThenLoadTemplatesResource() throws IOException {
		// GIVEN
		String template = "custom";

		// WHEN
		DocxTemplate docxTemplate = new DocxTemplate(template, null, properties);

		// THEN
		assertThat(entries(docxTemplate.getInputStream()).get("word/document.xml"), notNullValue());
	}

	@Test
	public void GivenTemplateFilePath_WhenOpen_ThenLoadFileRelativeToDocumentDir() throws IOException {
		// GIVEN
		File documentDir = new File("src/test/resources");

		// WHEN
		Map<String, String> relative = entries(DocxTemplate.open("custom-template.docx", documentDir));
		Map<String, String> nested = entries(DocxTemplate.open("../resources/templates/custom.docx", documentDir));
		Map<String, String> absolute = entries(DocxTemplate.open(new File("src/test/resources/custom-template.docx").getAbsolutePath(), new File("missing")));

		// THEN
		assertThat(relative.get("word/document.xml"), notNullValue());
		assertThat(nested.get("word/document.xml"), notNullValue());
		assertThat(absolute.get("word/document.xml"), notNullValue());
	}

	@Test
	public void GivenMissingTemplate_WhenOpen_ThenThrow() {
		// GIVEN
		File documentDir = new File("src/test/resources");

		// WHEN
		FileNotFoundException missingName = assertThrows(FileNotFoundException.class, () -> DocxTemplate.open("missing", documentDir));
		FileNotFoundException missingFile = assertThrows(FileNotFoundException.class, () -> DocxTemplate.open("missing.docx", documentDir));
		IllegalArgumentException invalidName = assertThrows(IllegalArgumentException.class, () -> DocxTemplate.open("my report", documentDir));

		// THEN
		assertThat(missingName.getMessage(), containsString("conf/templates/missing.docx"));
		assertThat(missingFile.getMessage(), containsString("missing.docx"));
		assertThat(invalidName.getMessage(), containsString("my report"));
	}

	private static Map<String, String> entries(InputStream stream) throws IOException {
		Map<String, String> entries = new HashMap<>();
		try (ZipInputStream zip = new ZipInputStream(stream)) {
			ZipEntry entry;
			while ((entry = zip.getNextEntry()) != null) {
				entries.put(entry.getName(), new String(zip.readAllBytes(), UTF_8));
			}
		}
		return entries;
	}

	@Test
	public void GivenBuiltInTemplatesIndex_WhenBuiltInTemplates_ThenListEveryBuiltInTemplateWithDescription() throws IOException {
		// GIVEN
		Set<String> files = new TreeSet<>();
		for (String file : new File("src/main/resources/templates").list()) {
			files.add(file.substring(0, file.length() - ".docx".length()));
		}

		// WHEN
		Map<String, String> templates = DocxTemplate.builtInTemplates();

		// THEN
		assertThat(templates.keySet(), equalTo(files));
		assertThat(templates.get("default"), containsString("cover page"));
		templates.values().forEach(description -> assertThat(description.isBlank(), equalTo(false)));
	}

	@Test
	public void GivenTemplatesDirectoryOnClassPath_WhenUserTemplates_ThenListItsFilesExceptBuiltInTemplates() throws IOException {
		// WHEN
		Map<String, File> templates = DocxTemplate.userTemplates();

		// THEN
		assertThat(templates.keySet(), contains("custom"));
		assertThat(templates.get("custom").getName(), equalTo("custom.docx"));
	}

	@Test
	public void GivenBuiltInTemplate_WhenBuiltInVariables_ThenReturnVariablesFromTemplateParts() throws IOException {
		// WHEN
		Set<String> invoice = DocxTemplate.builtInVariables("invoice");
		Set<String> report = DocxTemplate.builtInVariables("report");

		// THEN
		assertThat(invoice.contains("invoice.number"), equalTo(true));
		assertThat(invoice.contains("company.iban"), equalTo(true));
		// footer and document properties variables are found too
		assertThat(invoice.contains("company.registration"), equalTo(true));
		assertThat(report.contains("document.title"), equalTo(true));
		assertThat(report.contains("invoice.number"), equalTo(false));
	}

	@Test
	public void GivenMissingBuiltInTemplate_WhenBuiltInVariables_ThenThrow() {
		assertThrows(IOException.class, () -> DocxTemplate.builtInVariables("missing"));
		assertThrows(IllegalArgumentException.class, () -> DocxTemplate.builtInVariables("../default"));
	}

	/**
	 * Heading 1 style breaks page before, so a template page break paragraph with heading 1 style, e.g. after table of
	 * contents, would add a blank page.
	 */
	@Test
	public void GivenBuiltInTemplates_WhenReadBody_ThenNoHeading1PageBreakParagraph() throws IOException {
		java.util.regex.Pattern paragraph = java.util.regex.Pattern.compile("<w:p[ >](?:(?!</w:p>).)*</w:p>", java.util.regex.Pattern.DOTALL);
		for (String template : DocxTemplate.builtInTemplates().keySet()) {
			String xml = null;
			try (ZipInputStream zip = new ZipInputStream(getClass().getResourceAsStream("/templates/" + template + ".docx"))) {
				for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
					if (entry.getName().equals("word/document.xml")) {
						xml = new String(zip.readAllBytes(), UTF_8);
					}
				}
			}
			assertThat(template, xml, notNullValue());
			java.util.regex.Matcher matcher = paragraph.matcher(xml);
			while (matcher.find()) {
				String p = matcher.group();
				assertThat(template, p.contains("w:val=\"Heading1\"") && p.contains("w:type=\"page\""), equalTo(false));
			}
		}
	}
}
