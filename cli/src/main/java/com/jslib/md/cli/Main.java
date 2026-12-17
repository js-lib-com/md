package com.jslib.md.cli;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.jslib.md.CommandHandler;
import com.jslib.md.DocumentSources;
import com.jslib.md.cli.Arguments.Command;
import com.jslib.md.cli.Arguments.UsageException;
import com.jslib.md.docx.template.DocxTemplate;

/**
 * Markdown tools command line entry point. See <code>help/mdt.txt</code> resource for usage.
 * <p>
 * Logging is configured before any command handler class is loaded, so this class has no static logger; a logger is
 * created only after log level is set from command line options.
 */
public class Main {
	static final String PROGRAM = "mdt";

	static final int EXIT_SUCCESS = 0;
	static final int EXIT_FAILURE = 1;
	static final int EXIT_USAGE = 2;

	private static final String LOG_LEVEL_PROPERTY = "org.slf4j.simpleLogger.defaultLogLevel";

	public static void main(String... args) {
		int exitCode = run(System.out, System.err, args);
		if (exitCode != EXIT_SUCCESS) {
			System.exit(exitCode);
		}
	}

	static int run(PrintStream out, PrintStream err, String... args) {
		Arguments arguments;
		try {
			arguments = Arguments.parse(args);
		} catch (UsageException e) {
			err.printf("%s: %s%n", PROGRAM, e.getMessage());
			err.printf("Try '%s --help' for more information.%n", PROGRAM);
			return EXIT_USAGE;
		}

		if (arguments.help) {
			out.print(help(arguments.command));
			return EXIT_SUCCESS;
		}
		if (arguments.version) {
			out.printf("%s %s%n", PROGRAM, version());
			return EXIT_SUCCESS;
		}

		if (arguments.verbose) {
			System.setProperty(LOG_LEVEL_PROPERTY, "debug");
		} else if (arguments.quiet) {
			System.setProperty(LOG_LEVEL_PROPERTY, "error");
		}

		if (arguments.listTemplates) {
			return listTemplates(out, err, arguments);
		}

		if (!arguments.recursive) {
			return execute(err, arguments, arguments.documentDir, null);
		}

		List<File> documentDirs;
		try {
			documentDirs = DocumentSources.documentDirs(arguments.documentDir);
		} catch (IOException e) {
			return error(err, arguments, null, e);
		}
		if (documentDirs.isEmpty()) {
			err.printf("%s: error: no document directory found in '%s'%n", PROGRAM, arguments.documentDir);
			return EXIT_FAILURE;
		}
		// logger is created after log level is configured above, never as a static field
		Logger log = LoggerFactory.getLogger(Main.class);
		// keep going on failure so that one broken document does not block the others
		int exitCode = EXIT_SUCCESS;
		for (File documentDir : documentDirs) {
			log.info("Process document directory {}", documentDir);
			if (execute(err, arguments, documentDir, documentDir) != EXIT_SUCCESS) {
				exitCode = EXIT_FAILURE;
			}
		}
		return exitCode;
	}

	/** Execute command on document directory; error messages are prefixed with context, if not null. */
	private static int execute(PrintStream err, Arguments arguments, File documentDir, File context) {
		try {
			CommandHandler handler = arguments.command.handler(arguments);
			if (arguments.clean) {
				handler.clean(documentDir);
			} else {
				handler.execute(documentDir);
			}
			return EXIT_SUCCESS;
		} catch (Exception e) {
			return error(err, arguments, context, e);
		}
	}

	/**
	 * Print built-in and user defined Word templates, by name; a user defined template replaces the built-in one with the
	 * same name.
	 */
	private static int listTemplates(PrintStream out, PrintStream err, Arguments arguments) {
		Map<String, String> builtIn;
		Map<String, File> user;
		try {
			builtIn = DocxTemplate.builtInTemplates();
			user = DocxTemplate.userTemplates();
		} catch (Exception e) {
			return error(err, arguments, null, e);
		}
		int width = Stream.concat(builtIn.keySet().stream(), user.keySet().stream()).mapToInt(String::length).max().orElse(0) + 2;

		out.println("Built-in templates:");
		builtIn.forEach((name, description) -> {
			String replaced = user.containsKey(name) ? " (replaced by user template)" : "";
			out.printf("  %-" + width + "s%s%s%n", name, description, replaced);
		});
		out.println();
		out.println("User defined templates:");
		if (user.isEmpty()) {
			out.println("  none; add <name>.docx files to installation conf/templates directory");
		}
		user.forEach((name, file) -> out.printf("  %-" + width + "s%s%n", name, file));
		return EXIT_SUCCESS;
	}

	private static int error(PrintStream err, Arguments arguments, File context, Exception e) {
		if (context != null) {
			err.printf("%s: error: %s: %s%n", PROGRAM, context, message(e));
		} else {
			err.printf("%s: error: %s%n", PROGRAM, message(e));
		}
		if (arguments.verbose) {
			e.printStackTrace(err);
		}
		return EXIT_FAILURE;
	}

	static String help(Command command) {
		String resource = "/help/" + (command != null ? command.name : PROGRAM) + ".txt";
		try (InputStream stream = Main.class.getResourceAsStream(resource)) {
			if (stream == null) {
				throw new IllegalStateException("Missing help resource " + resource);
			}
			return new String(stream.readAllBytes(), UTF_8).replace("\r\n", "\n");
		} catch (IOException e) {
			throw new IllegalStateException("Fail to read help resource " + resource, e);
		}
	}

	/** Version from jar manifest; development when running from classes directory. */
	static String version() {
		String version = Main.class.getPackage().getImplementationVersion();
		return version != null ? version : "development";
	}

	private static String message(Throwable throwable) {
		String message = throwable.getMessage();
		return message != null && !message.isBlank() ? message : throwable.getClass().getSimpleName();
	}
}
