package com.jslib.md.cli;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThrows;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.jslib.md.cli.Arguments.Command;
import com.jslib.md.cli.Arguments.UsageException;

public class ArgumentsTest {
	private File dir;

	@Before
	public void beforeTest() throws IOException {
		dir = Files.createTempDirectory("ArgumentsTest").toFile();
	}

	@After
	public void afterTest() throws IOException {
		try (Stream<Path> paths = Files.walk(dir.toPath())) {
			for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
				Files.delete(path);
			}
		}
	}

	@Test
	public void GivenTranslateFile_WhenParse_ThenSetFileAndNearestProjectDirectory() throws IOException, UsageException {
		// GIVEN
		File chapters = new File(dir, "chapters");
		Files.createDirectories(chapters.toPath());
		Files.writeString(new File(dir, "document.properties").toPath(), "source.dir=chapters\n");
		File chapter = new File(chapters, "01-intro.md");
		Files.writeString(chapter.toPath(), "# Intro\n");
		File document = new File(dir, "document.md");
		Files.writeString(document.toPath(), "# Document\n");

		// WHEN
		Arguments chapterArguments = Arguments.parse("translate", chapter.getPath());
		Arguments documentArguments = Arguments.parse("translate", "--clean", document.getPath());
		Arguments directoryArguments = Arguments.parse("translate", dir.getPath());

		// THEN
		assertThat(chapterArguments.file, equalTo(chapter));
		assertThat(chapterArguments.documentDir, equalTo(dir.getAbsoluteFile()));
		assertThat(documentArguments.file, equalTo(document));
		assertThat(documentArguments.documentDir, equalTo(dir.getAbsoluteFile()));
		assertThat(documentArguments.clean, equalTo(true));
		assertThat(directoryArguments.file, nullValue());
	}

	@Test
	public void GivenFileWithoutProjectProperties_WhenFileDocumentDir_ThenReturnFileDirectory() throws IOException {
		// GIVEN
		File chapters = new File(dir, "chapters");
		Files.createDirectories(chapters.toPath());
		File chapter = new File(chapters, "01-intro.md");
		Files.writeString(chapter.toPath(), "# Intro\n");

		// WHEN
		File documentDir = Arguments.fileDocumentDir(chapter);

		// THEN
		// temporary directory ancestors are not expected to have document properties
		assertThat(documentDir, equalTo(chapters.getAbsoluteFile()));
	}

	@Test
	public void GivenFileWithOtherCommandOrRecursive_WhenParse_ThenThrow() throws IOException {
		// GIVEN
		File document = new File(dir, "document.md");
		Files.writeString(document.toPath(), "# Document\n");

		// WHEN
		String docxMessage = usageMessage("docx", document.getPath());
		String recursiveMessage = usageMessage("translate", "--recursive", document.getPath());

		// THEN
		assertThat(docxMessage, equalTo("file argument is not supported by docx command, use a working directory"));
		assertThat(recursiveMessage, equalTo("option --recursive cannot be used with a file argument"));
	}

	@Test
	public void GivenCommandOnly_WhenParse_ThenUseCurrentDirectory() throws UsageException {
		// GIVEN
		String command = "docx";

		// WHEN
		Arguments arguments = Arguments.parse(command);

		// THEN
		assertThat(arguments.command, equalTo(Command.DOCX));
		assertThat(arguments.documentDir, equalTo(new File(".")));
	}

	@Test
	public void GivenCommandDirectoryAndOptionsInAnyOrder_WhenParse_ThenRecognizeAll() throws UsageException {
		// GIVEN
		String[] optionCommandDirectory = { "-v", "xlsx", dir.getPath() };
		String[] commandDirectoryOption = { "translate", dir.getPath(), "--quiet" };

		// WHEN
		Arguments xlsxArguments = Arguments.parse(optionCommandDirectory);
		Arguments translateArguments = Arguments.parse(commandDirectoryOption);

		// THEN
		assertThat(xlsxArguments.command, equalTo(Command.XLSX));
		assertThat(xlsxArguments.documentDir, equalTo(dir));
		assertThat(xlsxArguments.verbose, equalTo(true));

		assertThat(translateArguments.command, equalTo(Command.TRANSLATE));
		assertThat(translateArguments.quiet, equalTo(true));
	}

	@Test
	public void GivenLegacyCommandOption_WhenParse_ThenAccept() throws UsageException {
		// GIVEN
		String[] docxOptionWithDirectory = { "--docx", dir.getPath() };
		String xlsxOption = "--xlsx";

		// WHEN
		Arguments docxArguments = Arguments.parse(docxOptionWithDirectory);
		Arguments xlsxArguments = Arguments.parse(xlsxOption);

		// THEN
		assertThat(docxArguments.command, equalTo(Command.DOCX));
		assertThat(xlsxArguments.command, equalTo(Command.XLSX));
	}

	@Test
	public void GivenRecursiveOption_WhenParse_ThenSetRecursive() throws UsageException {
		// GIVEN
		String[] recursive = { "docx", "--recursive", dir.getPath() };
		String[] recursiveBeforeCommand = { "--recursive", "--verbose", "docx", dir.getPath() };
		String[] notRecursive = { "docx", dir.getPath() };

		// WHEN
		Arguments recursiveArguments = Arguments.parse(recursive);
		Arguments recursiveBeforeCommandArguments = Arguments.parse(recursiveBeforeCommand);
		Arguments notRecursiveArguments = Arguments.parse(notRecursive);

		// THEN
		assertThat(recursiveArguments.recursive, equalTo(true));
		assertThat(recursiveArguments.documentDir, equalTo(dir));
		assertThat(recursiveBeforeCommandArguments.command, equalTo(Command.DOCX));
		assertThat(recursiveBeforeCommandArguments.recursive, equalTo(true));
		assertThat(recursiveBeforeCommandArguments.verbose, equalTo(true));
		assertThat(recursiveBeforeCommandArguments.documentDir, equalTo(dir));
		assertThat(notRecursiveArguments.recursive, equalTo(false));
	}

	@Test
	public void GivenCleanOption_WhenParse_ThenSetClean() throws UsageException {
		// GIVEN
		String[] clean = { "docx", "--clean", dir.getPath() };
		String[] recursiveClean = { "--recursive", "--clean", "xlsx" };
		String[] translateClean = { "translate", "--clean" };
		String[] notClean = { "docx", dir.getPath() };

		// WHEN
		Arguments cleanArguments = Arguments.parse(clean);
		Arguments recursiveCleanArguments = Arguments.parse(recursiveClean);
		Arguments translateCleanArguments = Arguments.parse(translateClean);
		Arguments notCleanArguments = Arguments.parse(notClean);

		// THEN
		assertThat(cleanArguments.clean, equalTo(true));
		assertThat(cleanArguments.documentDir, equalTo(dir));
		assertThat(recursiveCleanArguments.command, equalTo(Command.XLSX));
		assertThat(recursiveCleanArguments.clean, equalTo(true));
		assertThat(recursiveCleanArguments.recursive, equalTo(true));
		assertThat(translateCleanArguments.clean, equalTo(true));
		assertThat(notCleanArguments.clean, equalTo(false));
	}

	@Test
	public void GivenLanguageOption_WhenParse_ThenCollectLanguages() throws UsageException {
		// GIVEN
		String[] separateValue = { "docx", "--language", "ro", dir.getPath() };
		String[] equalSignValue = { "--language=ro,de", "translate" };
		String[] repeatedOption = { "translate", "--language", "ro, de", "--language", "ro,fr" };
		String[] noLanguage = { "docx" };

		// WHEN
		Arguments separateValueArguments = Arguments.parse(separateValue);
		Arguments equalSignValueArguments = Arguments.parse(equalSignValue);
		Arguments repeatedOptionArguments = Arguments.parse(repeatedOption);
		Arguments noLanguageArguments = Arguments.parse(noLanguage);

		// THEN
		assertThat(separateValueArguments.languages, contains("ro"));
		assertThat(separateValueArguments.documentDir, equalTo(dir));
		assertThat(equalSignValueArguments.languages, contains("ro", "de"));
		assertThat(repeatedOptionArguments.languages, contains("ro", "de", "fr"));
		assertThat(noLanguageArguments.languages, empty());
	}

	@Test
	public void GivenLanguagesOption_WhenParse_ThenThrowUnknownOption() {
		// GIVEN
		String[] separateValue = { "docx", "--languages", "ro" };
		String[] equalSignValue = { "--languages=ro", "translate" };

		// WHEN
		UsageException separateValueException = assertThrows(UsageException.class, () -> Arguments.parse(separateValue));
		UsageException equalSignValueException = assertThrows(UsageException.class, () -> Arguments.parse(equalSignValue));

		// THEN
		assertThat(separateValueException.getMessage(), equalTo("unknown option '--languages'"));
		assertThat(equalSignValueException.getMessage(), equalTo("unknown option '--languages=ro'"));
	}

	@Test
	public void GivenHelpOrVersion_WhenParse_ThenSkipValidation() throws UsageException {
		// GIVEN
		String[] longHelp = { "--help" };
		String[] shortHelp = { "-h" };
		String[] commandShortHelp = { "docx", "-h" };
		String[] helpWithMissingDirectory = { "docx", "missing-directory", "--help" };
		String[] shortVersion = { "-V" };

		// WHEN
		Arguments longHelpArguments = Arguments.parse(longHelp);
		Arguments shortHelpArguments = Arguments.parse(shortHelp);
		Arguments commandShortHelpArguments = Arguments.parse(commandShortHelp);
		Arguments helpWithMissingDirectoryArguments = Arguments.parse(helpWithMissingDirectory);
		Arguments shortVersionArguments = Arguments.parse(shortVersion);

		// THEN
		assertThat(longHelpArguments.help, equalTo(true));
		assertThat(shortHelpArguments.command, nullValue());
		assertThat(commandShortHelpArguments.command, equalTo(Command.DOCX));
		assertThat(helpWithMissingDirectoryArguments.help, equalTo(true));
		assertThat(shortVersionArguments.version, equalTo(true));
	}

	@Test
	public void GivenInvalidArguments_WhenParse_ThenThrowWithMessage() {
		// GIVEN
		String[] noArguments = {};
		String[] optionOnly = { "-v" };
		String[] unknownCommand = { "pdf" };
		String[] unknownOption = { "docx", "--pdf" };
		String[] extraArgument = { "docx", ".", "extra" };
		String[] twoCommands = { "--docx", "--xlsx" };
		String[] verboseAndQuiet = { "docx", "-v", "-q" };
		String[] missingDirectory = { "docx", "missing-directory" };
		String[] missingLanguage = { "docx", "--language" };
		String[] emptyLanguage = { "docx", "--language=ro,,de" };

		// WHEN
		String noArgumentsMessage = usageMessage(noArguments);
		String optionOnlyMessage = usageMessage(optionOnly);
		String unknownCommandMessage = usageMessage(unknownCommand);
		String unknownOptionMessage = usageMessage(unknownOption);
		String extraArgumentMessage = usageMessage(extraArgument);
		String twoCommandsMessage = usageMessage(twoCommands);
		String verboseAndQuietMessage = usageMessage(verboseAndQuiet);
		String missingDirectoryMessage = usageMessage(missingDirectory);
		String missingLanguageMessage = usageMessage(missingLanguage);
		String emptyLanguageMessage = usageMessage(emptyLanguage);

		// THEN
		assertThat(noArgumentsMessage, equalTo("missing command"));
		assertThat(optionOnlyMessage, equalTo("missing command"));
		assertThat(unknownCommandMessage, equalTo("unknown command 'pdf'"));
		assertThat(unknownOptionMessage, equalTo("unknown option '--pdf'"));
		assertThat(extraArgumentMessage, equalTo("unexpected argument 'extra'"));
		assertThat(twoCommandsMessage, equalTo("only one command is allowed"));
		assertThat(verboseAndQuietMessage, equalTo("options --verbose and --quiet cannot be used together"));
		assertThat(missingDirectoryMessage, equalTo("working directory not found 'missing-directory'"));
		assertThat(missingLanguageMessage, equalTo("option --language requires a value, e.g. --language ro"));
		assertThat(emptyLanguageMessage, equalTo("invalid language list 'ro,,de'"));
	}

	private static String usageMessage(String... args) {
		UsageException exception = assertThrows(UsageException.class, () -> Arguments.parse(args));
		return exception.getMessage();
	}

	@Test
	public void GivenManCommandWithFileAndGzip_WhenParse_ThenManFileAndGzip() throws Exception {
		// GIVEN
		File source = new File(dir, "tool.1.md");
		Files.writeString(source.toPath(), "# TOOL(1)\n");

		// WHEN
		Arguments arguments = Arguments.parse("man", "--gzip", source.getPath());

		// THEN
		assertThat(arguments.command, equalTo(Command.MAN));
		assertThat(arguments.file, equalTo(source));
		assertThat(arguments.gzip, equalTo(true));
	}

	@Test
	public void GivenManCommandWithSetVersion_WhenParse_ThenManualVersion() throws Exception {
		// WHEN
		Arguments separateValue = Arguments.parse("man", "--set-version", "1.2.0", dir.getPath());
		Arguments equalValue = Arguments.parse("man", "--set-version=1.2.0", dir.getPath());
		Arguments noOption = Arguments.parse("man", dir.getPath());

		// THEN
		assertThat(separateValue.manualVersion, equalTo("1.2.0"));
		assertThat(equalValue.manualVersion, equalTo("1.2.0"));
		assertThat(noOption.manualVersion, nullValue());
	}

	@Test
	public void GivenSetVersionWithOtherCommandOrNoValue_WhenParse_ThenUsageException() {
		UsageException otherCommand = assertThrows(UsageException.class, () -> Arguments.parse("docx", "--set-version", "1.2.0", dir.getPath()));
		UsageException noValue = assertThrows(UsageException.class, () -> Arguments.parse("man", "--set-version"));
		assertThat(otherCommand.getMessage(), equalTo("option --set-version is not supported by docx command"));
		assertThat(noValue.getMessage(), equalTo("option --set-version requires a value, e.g. --set-version 1.0.0"));
	}

	@Test
	public void GivenShortOptions_WhenParse_ThenSameAsLongOptions() throws UsageException {
		// GIVEN
		String[] docx = { "-R", "docx", "-c", "-l", "ro,de", dir.getPath() };
		String[] man = { "man", "-z", "-s", "1.2.0", dir.getPath() };

		// WHEN
		Arguments docxArguments = Arguments.parse(docx);
		Arguments manArguments = Arguments.parse(man);

		// THEN
		assertThat(docxArguments.command, equalTo(Command.DOCX));
		assertThat(docxArguments.recursive, equalTo(true));
		assertThat(docxArguments.clean, equalTo(true));
		assertThat(docxArguments.languages, contains("ro", "de"));
		assertThat(docxArguments.documentDir, equalTo(dir));
		assertThat(manArguments.command, equalTo(Command.MAN));
		assertThat(manArguments.gzip, equalTo(true));
		assertThat(manArguments.manualVersion, equalTo("1.2.0"));
	}

	@Test
	public void GivenShortOptionWithoutValue_WhenParse_ThenUsageExceptionNamesShortOption() {
		assertThat(usageMessage("docx", "-l"), equalTo("option -l requires a value, e.g. -l ro"));
		assertThat(usageMessage("man", "-s"), equalTo("option -s requires a value, e.g. -s 1.0.0"));
	}

	@Test
	public void GivenGzipWithOtherCommand_WhenParse_ThenUsageException() {
		UsageException exception = assertThrows(UsageException.class, () -> Arguments.parse("docx", "--gzip", dir.getPath()));
		assertThat(exception.getMessage(), equalTo("option --gzip is not supported by docx command"));
	}
	@Test
	public void GivenTemplateOption_WhenParse_ThenSetTemplate() throws UsageException {
		// GIVEN
		String[] longOption = { "docx", "--template", "report", dir.getPath() };
		String[] equalOption = { "docx", "--template=templates/report.docx", dir.getPath() };
		String[] shortOption = { "-t", "report", "docx", dir.getPath() };

		// WHEN
		Arguments longArguments = Arguments.parse(longOption);
		Arguments equalArguments = Arguments.parse(equalOption);
		Arguments shortArguments = Arguments.parse(shortOption);

		// THEN
		assertThat(longArguments.template, equalTo("report"));
		assertThat(equalArguments.template, equalTo("templates/report.docx"));
		assertThat(shortArguments.template, equalTo("report"));
	}

	@Test
	public void GivenTemplateOptionWithOtherCommandOrWithoutValue_WhenParse_ThenThrow() {
		// GIVEN
		String path = dir.getPath();

		// WHEN
		String xlsxMessage = usageMessage("xlsx", "--template", "report", path);
		String missingMessage = usageMessage("docx", path, "-t");
		String blankMessage = usageMessage("docx", "--template=", path);

		// THEN
		assertThat(xlsxMessage, equalTo("option --template is not supported by xlsx command"));
		assertThat(missingMessage, equalTo("option -t requires a value, e.g. -t report"));
		assertThat(blankMessage, equalTo("invalid template ''"));
	}

	@Test
	public void GivenListTemplatesOption_WhenParse_ThenSetListTemplatesWithoutWorkingDirectory() throws UsageException {
		// GIVEN
		String[] longOption = { "docx", "--list-templates" };
		String[] shortOption = { "-T", "docx", "missing-dir" };

		// WHEN
		Arguments longArguments = Arguments.parse(longOption);
		Arguments shortArguments = Arguments.parse(shortOption);

		// THEN
		assertThat(longArguments.listTemplates, equalTo(true));
		assertThat(longArguments.documentDir, equalTo(null));
		assertThat(shortArguments.listTemplates, equalTo(true));
	}

	@Test
	public void GivenListTemplatesOptionWithOtherCommand_WhenParse_ThenThrow() {
		// WHEN
		String message = usageMessage("xlsx", "--list-templates");

		// THEN
		assertThat(message, equalTo("option --list-templates is not supported by xlsx command"));
	}

	@Test
	public void GivenSampleOption_WhenParse_ThenSetSampleWithWorkingDirectoryThatMayNotExist() throws UsageException {
		// WHEN
		Arguments longArguments = Arguments.parse("docx", "--sample", "invoice", "new-invoice");
		Arguments equalsArguments = Arguments.parse("docx", "--sample=report");
		Arguments shortArguments = Arguments.parse("-S", "nda", "docx");

		// THEN
		assertThat(longArguments.sample, equalTo("invoice"));
		assertThat(longArguments.documentDir, equalTo(new java.io.File("new-invoice")));
		assertThat(equalsArguments.sample, equalTo("report"));
		assertThat(equalsArguments.documentDir, equalTo(new java.io.File(".")));
		assertThat(shortArguments.sample, equalTo("nda"));
	}

	@Test
	public void GivenInvalidSampleOption_WhenParse_ThenThrow() {
		assertThat(usageMessage("xlsx", "--sample", "invoice"), equalTo("option --sample is not supported by xlsx command"));
		assertThat(usageMessage("docx", "--sample"), equalTo("option --sample requires a template name, e.g. --sample invoice"));
		assertThat(usageMessage("docx", "--sample", "invoice", "--recursive"), equalTo("option --sample cannot be used with other options"));
		assertThat(usageMessage("docx", "-S", "invoice", "-t", "report"), equalTo("option --sample cannot be used with other options"));
	}
}
