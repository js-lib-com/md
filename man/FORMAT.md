# Manual page Markdown format

`mdt man` converts a Markdown file to a Linux manual page written with groff `man` macros. The source is plain
CommonMark with GitHub tables. A few conventions tell the converter which parts are the title, the sections and the
option lists. This file describes those conventions. `deb/src/deb/man/mdt.1.md` is a complete example.

## File name

A manual source is named `<name>.<section>.md`, e.g. `mdt.1.md`, `mdt-config.5.md` or `foo.3p.md`. The section is a
digit from 1 to 9, optionally followed by a suffix of letters and digits. Generated pages are written beside the
source, with the `.md` extension removed, e.g. `mdt.1`, or with `.gz` appended when `--gzip` is used, e.g. `mdt.1.gz`.
Without a file argument, `mdt man` converts every file in the directory that matches this pattern. Other Markdown files
are ignored.

## Page skeleton

```markdown
# MDT(1) — User Commands

mdt @VERSION@

## NAME

**mdt** — generate Word documents from Markdown sources

## SYNOPSIS

**mdt** *command* [*options*] [*working-dir*]\
**mdt** *command* **--help**

## DESCRIPTION

**mdt** generates ...

## OPTIONS

**-h**, **--help**
: Show help.

## SEE ALSO

**pandoc**(1)
```

### Title

The page starts with exactly one first level heading: `# NAME(SECTION) — Manual`.

| Part      | Example        | Use                                                                    |
|-----------|----------------|------------------------------------------------------------------------|
| `NAME`    | `MDT`          | Page name shown in header corners; upper case by convention            |
| `SECTION` | `1`            | Manual section; should match the section in the file name, not checked |
| `Manual`  | `User Commands`| Optional manual name shown in header center, after an em dash, en dash or hyphen |

The heading is written as `.TH`. A heading that does not match `NAME(SECTION)` is an error. The date field is left
empty.

### Footer

A paragraph placed directly after the title is not page text: it becomes the footer source, shown in the bottom left
corner, usually `program version`. Use `@VERSION@` and `mdt man --set-version 1.2.0` to fill the version at build
time. Without `--set-version`, the token is left as it is. Write `\@VERSION@` for a token that must never be replaced.

If you want no footer, the next element after the title must be a heading. Any paragraph in that position is taken as
the footer.

### Sections

`## HEADING` is a section (`.SH`) and `### Heading` is a subsection (`.SS`). Deeper headings are treated as
subsections too. Use the usual man page sections, in this order, upper case: `NAME`, `SYNOPSIS`, `DESCRIPTION`,
`COMMANDS`, `OPTIONS`, `ENVIRONMENT`, `FILES`, `EXIT STATUS`, `EXAMPLES`, `SEE ALSO`. Only `NAME` gets special
treatment; the others are free form.

### NAME section

Write one paragraph: `**name** — one line description`. List several names separated by commas, e.g.
`**mdt**, **mdt-gui** — ...`. Formatting is dropped and the first dash surrounded by spaces, em dash, en dash or hyphen,
is written as `\-`. That is the plain `name \- description` form that `apropos`, `whatis` and `mandb` index.

### SYNOPSIS

End every line but the last with a backslash, or with two spaces, so that each command form stays on its own line.
Without the line break, lines are joined into one filled paragraph.

## Fonts

Follow the man page convention: bold for text typed as is, italic for text the user replaces.

| Markdown             | Use                                                 | Example                        |
|----------------------|-----------------------------------------------------|--------------------------------|
| `**text**`           | Commands, options, literal values, other page names | `**--clean**`, `**mdt**(1)`    |
| `*text*`             | Arguments, placeholders, file paths                 | `*file*`, `*/etc/mdt/x.conf*`  |
| `***text***`         | Bold italic; rarely needed                          |                                |
| `` `text` ``         | Shown as plain roman text, no special font          | `` `document_ro.md` ``         |
| plain text           | Roman                                               |                                |

Fonts can be mixed without spaces, e.g. `**--language** *lang*[,*lang*...]` or `[*options*]`; the converter picks
the matching alternating font macro, e.g. `.BR` or `.RI`.

Dashes are handled for you. In bold text every `-` becomes a minus sign (`\-`), so options copied from the page work
in a shell. In other text, a dash between two letters or digits stays a hyphen, e.g. `user-guide`; other dashes become
minus signs. Backslashes are written as `\e`, and lines starting with `.` or `'` are protected, so plain text is never
taken as a groff request.

## Tagged paragraphs

A term on one line followed directly by a line starting with a colon is a tagged paragraph (`.TP`): the term at the
left margin, the description indented below it. Use it for commands, options, environment variables, files and
examples:

```markdown
**--language** *lang*[,*lang*...]
: Work on these translation languages only, e.g. `ro`. Description may continue
on more source lines.

*/etc/mdt/defaults.properties*
: Installation defaults.
```

- The term is the first line only; no blank line between term and `: description`.
- Separate tagged paragraphs with a blank line.
- A description has one paragraph. A following paragraph starts with `.PP` and is not indented.

## Other blocks

| Markdown                     | Man page                                                                      |
|------------------------------|-------------------------------------------------------------------------------|
| Paragraph                    | Filled text; source line breaks are not kept, paragraphs separated by `.PP`   |
| Bullet list                  | `.IP \(bu`; nested lists indented with `.RS`/`.RE`                            |
| Ordered list                 | `.IP 1.` and so on, starting from the Markdown start number                   |
| Code block, fenced or indented | `.EX`/`.EE`, indented 4, lines kept verbatim; language tag ignored          |
| Block quote                  | Indented text, `.RS 4`/`.RE`                                                  |
| Two column table             | Tagged paragraphs, first column as term; **header row is not shown**          |
| Three or more columns table  | `tbl` table: bold header, column alignment from `:---:` markers, widest column filling the line |
| Link `[text](url)`           | `text <url>`; only the URL if text and URL are the same, e.g. `<https://...>` |
| Image                        | Alt text only                                                                 |
| HTML, thematic break `---`   | Dropped                                                                       |

A page with a three or more columns table starts with the `'\" t` line, so that `man` runs the `tbl` preprocessor.

## Checking the result

```sh
mdt man mdt.1.md
man ./mdt.1                    # view the page
groff -man -ww -z mdt.1        # report groff warnings, no output
```
