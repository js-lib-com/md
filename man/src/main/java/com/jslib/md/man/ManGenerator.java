package com.jslib.md.man;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.GZIPOutputStream;

import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.jslib.md.CommandHandler;
import com.jslib.md.Markdown;
import com.jslib.md.NaturalOrder;

/**
 * Convert a Linux manual page from Markdown to groff, using man macros, optionally gzipped. Markdown source follows
 * this layout:
 * <ul>
 * <li>first level heading is the title line, <code># NAME(SECTION) — Manual</code>, e.g. <code># MDT(1) — User
 * Commands</code>, optionally followed by a paragraph used as footer source, e.g. <code>mdt 1.0.0</code>,
 * <li>second level headings are sections, e.g. <code>## SYNOPSIS</code>, third level headings are subsections,
 * <li>paragraph with a term line followed by a <code>: description</code> line is a tagged paragraph, that is, a
 * definition list item,
 * <li>lines ended with hard line break, trailing backslash or two spaces, are kept on separate lines, e.g. synopsis,
 * <li>tables are rendered with tbl preprocessor, lists, code blocks and block quotes as indented blocks,
 * <li><code>NAME</code> section content is written as plain text, with em dash replaced by groff dash, as required by
 * apropos and mandb.
 * </ul>
 * As command handler, converts a single manual source file or every manual source from document directory, that is, a
 * file named <code>name.section.md</code>, e.g. <code>mdt.1.md</code>, to a groff file beside it, with Markdown
 * extension removed, e.g. <code>mdt.1</code>, or with <code>.gz</code> extension, e.g. <code>mdt.1.gz</code>.
 * <p>
 * If a version is given, <code>@VERSION@</code> tokens from Markdown source are replaced by it, e.g. in footer
 * paragraph <code>mdt @VERSION@</code>; otherwise tokens are left as they are. A token escaped with backslash, e.g.
 * <code>\@VERSION@</code>, is never replaced, and Markdown renders it as <code>@VERSION@</code>.
 */
public class ManGenerator implements CommandHandler {
	private static final Logger log = LoggerFactory.getLogger(ManGenerator.class);

	/** Manual source file name: name, section number with optional suffix, e.g. 3p, and Markdown extension. */
	/** Version token, not preceded by backslash, Markdown escape for a literal token. */
	private static final Pattern VERSION_TOKEN = Pattern.compile("(?<!\\\\)@VERSION@");

	private static final Pattern SOURCE = Pattern.compile(".+\\.[1-9][a-z0-9]*\\.md");

	/**
	 * Command line entry point: <code>ManGenerator source.md target [version]</code>. Target is gzipped if its name
	 * ends with <code>.gz</code>, e.g. <code>mdt.1.gz</code>; optional version replaces <code>@VERSION@</code> tokens.
	 */
	public static void main(String... args) throws IOException {
		if (args.length != 2 && args.length != 3) {
			throw new IllegalArgumentException("Usage: ManGenerator <source.md> <target>[.gz] [version]");
		}
		new ManGenerator(null, false, args.length == 3 ? args[2] : null).generate(Path.of(args[0]), Path.of(args[1]));
	}

	private final Parser parser = Markdown.parser();
	/** Manual source file to convert; if null, all manual sources from document directory. */
	private final File file;
	private final boolean gzip;
	/** Value for @VERSION@ tokens, null to leave tokens unchanged. */
	private final String version;

	/** Converter, for {@link #convert(String)} and {@link #generate(Path, Path)} use. */
	public ManGenerator() {
		this(null, false, null);
	}

	/**
	 * Command handler converting given file, or all manual sources if null, to groff, gzipped if requested, with
	 * <code>@VERSION@</code> tokens replaced by version, if not null.
	 */
	public ManGenerator(File file, boolean gzip, String version) {
		this.file = file;
		this.gzip = gzip;
		this.version = version;
	}

	@Override
	public void execute(File documentDir) throws IOException {
		List<Path> sources = sources(documentDir);
		if (sources.isEmpty()) {
			throw new IOException("Missing manual source, e.g. name.1.md, in " + documentDir);
		}
		for (Path source : sources) {
			Path target = target(source, gzip);
			log.info("Generate {}", target);
			generate(source, target);
		}
	}

	/** Delete generated manual pages, both plain and gzipped, whatever gzip option. */
	@Override
	public void clean(File documentDir) throws IOException {
		for (Path source : sources(documentDir)) {
			CommandHandler.delete(target(source, false).toFile());
			CommandHandler.delete(target(source, true).toFile());
		}
	}

	private List<Path> sources(File documentDir) throws IOException {
		if (file != null) {
			if (!SOURCE.matcher(file.getName()).matches()) {
				throw new IOException("Not a manual source, expected name.section.md, e.g. name.1.md: " + file);
			}
			return List.of(file.toPath());
		}
		List<Path> sources = new ArrayList<>();
		try (Stream<Path> files = Files.list(documentDir.toPath())) {
			files.filter(path -> Files.isRegularFile(path) && SOURCE.matcher(path.getFileName().toString()).matches()).forEach(sources::add);
		}
		sources.sort((path1, path2) -> NaturalOrder.INSTANCE.compare(path1.getFileName().toString(), path2.getFileName().toString()));
		return sources;
	}

	/** Target file beside source, Markdown extension removed, e.g. mdt.1, or replaced by .gz, e.g. mdt.1.gz. */
	private static Path target(Path source, boolean gzip) {
		String name = source.getFileName().toString();
		name = name.substring(0, name.length() - ".md".length());
		return source.resolveSibling(gzip ? name + ".gz" : name);
	}

	/** Convert Markdown source file to groff target file, gzipped with the best compression if target ends with .gz. */
	public void generate(Path source, Path target) throws IOException {
		String markdown = Files.readString(source, UTF_8);
		if (version != null) {
			markdown = VERSION_TOKEN.matcher(markdown).replaceAll(Matcher.quoteReplacement(version));
		}
		String groff = convert(markdown);
		Path parent = target.toAbsolutePath().getParent();
		if (parent != null) {
			Files.createDirectories(parent);
		}
		try (OutputStream stream = open(target)) {
			stream.write(groff.getBytes(UTF_8));
		}
	}

	/** Convert Markdown manual page to groff man source. */
	public String convert(String markdown) {
		Node document = parser.parse(markdown);
		ManVisitor visitor = new ManVisitor();
		document.accept(visitor);
		return visitor.groff();
	}

	private static OutputStream open(Path target) throws IOException {
		OutputStream stream = Files.newOutputStream(target);
		if (!target.getFileName().toString().endsWith(".gz")) {
			return stream;
		}
		// Debian policy requires manual pages compressed with gzip -9
		return new GZIPOutputStream(stream) {
			{
				def.setLevel(Deflater.BEST_COMPRESSION);
			}
		};
	}
}
