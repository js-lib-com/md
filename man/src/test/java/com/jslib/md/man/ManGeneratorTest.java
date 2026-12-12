package com.jslib.md.man;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

import org.junit.Before;
import org.junit.Test;

public class ManGeneratorTest {
	private ManGenerator generator;

	@Before
	public void beforeTest() {
		generator = new ManGenerator();
	}

	@Test
	public void GivenTitleAndFooter_WhenConvert_ThenTitleMacro() {
		// GIVEN
		String markdown = "# MDT(1) — User Commands\n\nmdt 1.0.0\n\n## NAME\n\n**mdt** — generate documents\n\n## SEE ALSO\n";

		// WHEN
		String groff = generator.convert(markdown);

		// THEN
		assertThat(groff, equalTo(".TH MDT 1 \"\" \"mdt 1.0.0\" \"User Commands\"\n" //
				+ ".SH NAME\n" //
				+ "mdt \\- generate documents\n" //
				+ ".SH SEE ALSO\n"));
	}

	@Test(expected = IllegalArgumentException.class)
	public void GivenTitleWithoutSection_WhenConvert_ThenException() {
		generator.convert("# MDT\n");
	}

	@Test
	public void GivenParagraphs_WhenConvert_ThenFontMacrosAndPlainTextLines() {
		// GIVEN
		String markdown = "## DESCRIPTION\n\nFirst **bold** and *italic*,\nsecond line.\n\n.dot and -dash and user-guide\n";

		// WHEN
		String groff = generator.convert(markdown);

		// THEN
		assertThat(groff, equalTo(".SH DESCRIPTION\n" //
				+ "First\n" //
				+ ".B bold\n" //
				+ "and\n" //
				+ ".IR italic ,\n" //
				+ "second line.\n" //
				+ ".PP\n" //
				+ "\\&.dot and \\-dash and user-guide\n"));
	}

	@Test
	public void GivenLongText_WhenConvert_ThenWrapLines() {
		String groff = generator.convert("word ".repeat(20) + "\n");
		assertThat(groff, equalTo("word ".repeat(15).strip() + "\n" + "word ".repeat(5).strip() + "\n"));
	}

	@Test
	public void GivenAlternatingFonts_WhenConvert_ThenAlternatingFontMacro() {
		String groff = generator.convert("**mdt** *command* [*options*] [*working-dir*|*file*]\n");
		assertThat(groff, equalTo(".B mdt\n.I command\n.RI [ options ]\n.RI [ working-dir | file ]\n"));
	}

	@Test
	public void GivenBoldAndItalicWithoutSpace_WhenConvert_ThenBoldItalicMacro() {
		String groff = generator.convert("**\\*\\_**_lang_**.\\***\n");
		assertThat(groff, equalTo(".BI *_ lang .*\n"));
	}

	@Test
	public void GivenBoldItalic_WhenConvert_ThenFontEscapes() {
		String groff = generator.convert("***lang***\n");
		assertThat(groff, equalTo("\\f(BIlang\\fR\n"));
	}

	@Test
	public void GivenHardLineBreaks_WhenConvert_ThenBreakMacro() {
		String groff = generator.convert("**mdt** *command*\\\n**mdt update**\n");
		assertThat(groff, equalTo(".B mdt\n.I command\n.br\n.B mdt update\n"));
	}

	@Test
	public void GivenDefinition_WhenConvert_ThenTaggedParagraphWithSingleLineTag() {
		// GIVEN
		String markdown = "## OPTIONS\n\n**-h**, **--help**\n: Show help.\n\n**--language** *lang*[,*lang*...]\n: Languages.\n\nAfter.\n";

		// WHEN
		String groff = generator.convert(markdown);

		// THEN
		assertThat(groff, equalTo(".SH OPTIONS\n" //
				+ ".TP\n" //
				+ ".BR \\-h \", \" \\-\\-help\n" //
				+ "Show help.\n" //
				+ ".TP\n" //
				+ ".BR \\-\\-language \" \\fIlang\\fR[,\\fIlang\\fR...]\"\n" //
				+ "Languages.\n" //
				+ ".PP\n" //
				+ "After.\n"));
	}

	@Test
	public void GivenCodeBlock_WhenConvert_ThenExampleMacros() {
		String groff = generator.convert("Example:\n\n```sh\nmdt docx --clean\n  .indented\\path\n```\n");
		assertThat(groff, equalTo("Example:\n.PP\n.RS 4\n.EX\nmdt docx \\-\\-clean\n  .indented\\epath\n.EE\n.RE\n"));
	}

	@Test
	public void GivenNonAsciiCharacters_WhenConvert_ThenUnicodeEscapes() {
		// GIVEN
		// em dash, Romanian s with comma below, astral plane emoji, in heading, text, bold and code block
		String markdown = "# MDT(1) — Manual de utilizare\n\nmdt — Iași\n\n## DESCRIERE\n\nAș — **ș** 😀\n\n```\nș\n```\n";

		// WHEN
		String groff = generator.convert(markdown);

		// THEN
		assertThat(groff, equalTo(".TH MDT 1 \"\" \"mdt \\[u2014] Ia\\[u0219]i\" \"Manual de utilizare\"\n" //
				+ ".SH DESCRIERE\n" //
				+ "A\\[u0219] \\[u2014]\n" //
				+ ".B \\[u0219]\n" //
				+ "\\[u1F600]\n" //
				+ ".PP\n.RS 4\n.EX\n\\[u0219]\n.EE\n.RE\n"));
	}

	@Test
	public void GivenLists_WhenConvert_ThenIndentedParagraphs() {
		String groff = generator.convert("- one\n- two\n  - nested\n\n1. first\n");
		assertThat(groff, equalTo(".IP \\(bu 2\none\n.IP \\(bu 2\ntwo\n.RS\n.IP \\(bu 2\nnested\n.RE\n" //
				+ ".PP\n.IP 1. 4\nfirst\n"));
	}

	@Test
	public void GivenTwoColumnsTable_WhenConvert_ThenTaggedParagraphs() {
		// GIVEN
		String markdown = "Codes:\n\n| Code | Meaning |\n|---|---|\n| **0** | Success, all done. |\n| 1 | |\n";

		// WHEN
		String groff = generator.convert(markdown);

		// THEN
		assertThat(groff, equalTo("Codes:\n.TP\n.B 0\nSuccess, all done.\n.TP\n1\n"));
	}

	@Test
	public void GivenWideTable_WhenConvert_ThenTblTableAndPreprocessorHint() {
		// GIVEN
		String markdown = "| Name | Description | Default |\n|---|---|---|\n| **a** | First, long. | 1 |\n| b | | |\n";

		// WHEN
		String groff = generator.convert(markdown);

		// THEN
		assertThat(groff, equalTo("'\\\" t\n" //
				+ ".TS\n" //
				+ "lb lb lb\n" //
				+ "l lx l.\n" //
				+ "T{\nName\nT}\tT{\nDescription\nT}\tT{\nDefault\nT}\n" //
				+ "_\n" //
				+ "T{\n.B a\nT}\tT{\nFirst, long.\nT}\tT{\n1\nT}\n" //
				+ "T{\nb\nT}\t\t\n" //
				+ ".TE\n"));
	}

	@Test
	public void GivenLinks_WhenConvert_ThenDestinationShownIfDifferent() {
		String groff = generator.convert("<https://js-lib.com> and [site](https://site.com)\n");
		assertThat(groff, equalTo("https://js-lib.com and site <https://site.com>\n"));
	}

	@Test
	public void GivenVersion_WhenGenerate_ThenAppendVersionToFooter() throws IOException {
		// GIVEN
		Path dir = Files.createTempDirectory("ManGeneratorTest");
		Path source = dir.resolve("test.1.md");
		Path target = dir.resolve("test.1");
		// text looking like a version token is not special
		Files.writeString(source, "# TEST(1)\n\ntest\n\n## NAME\n\ntest - version @VERSION@\n", UTF_8);

		try {
			// WHEN
			ManGenerator.main(source.toString(), target.toString(), "1.2.0");

			// THEN
			assertThat(Files.readString(target, UTF_8), equalTo(".TH TEST 1 \"\" \"test 1.2.0\" \"\"\n.SH NAME\ntest \\- version @VERSION@\n"));
		} finally {
			Files.deleteIfExists(target);
			Files.deleteIfExists(source);
			Files.deleteIfExists(dir);
		}
	}

	@Test
	public void GivenVersionAndNoFooter_WhenConvert_ThenVersionIsFooter() {
		String groff = new ManGenerator(null, false, "1.2.0").convert("# TEST(1)\n\n## NAME\n");
		assertThat(groff, equalTo(".TH TEST 1 \"\" 1.2.0 \"\"\n.SH NAME\n"));
	}

	@Test
	public void GivenGzipTarget_WhenGenerate_ThenCompressed() throws IOException {
		// GIVEN
		Path dir = Files.createTempDirectory("ManGeneratorTest");
		Path source = dir.resolve("test.1.md");
		Path target = dir.resolve("man/test.1.gz");
		Files.writeString(source, "# TEST(1)\n\n## NAME\n\ntest - a test\n", UTF_8);

		try {
			// WHEN
			ManGenerator.main(source.toString(), target.toString());

			// THEN
			try (InputStream stream = new GZIPInputStream(Files.newInputStream(target))) {
				String groff = new String(stream.readAllBytes(), UTF_8);
				assertThat(groff, startsWith(".TH TEST 1 \"\" \"\" \"\"\n"));
			}
		} finally {
			Files.deleteIfExists(target);
			Files.deleteIfExists(target.getParent());
			Files.deleteIfExists(source);
			Files.deleteIfExists(dir);
		}
	}
}
