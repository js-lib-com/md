# MDT-MAN-FORMAT(7) — Miscellaneous Information Manual

mdt @VERSION@

## NAME

**mdt-man-format** — Markdown format of manual page sources converted by mdt man

## SYNOPSIS

```
# NAME(SECTION) — Manual

footer

## SECTION

**term**
: description
```

## DESCRIPTION

**mdt man** converts a Markdown file to a Linux manual page written with groff **man** macros, see **groff_man**(7). The source is plain CommonMark with GitHub tables. A few conventions tell the converter which parts are the title, the sections and the option lists; this page describes them. The **mdt**(1) manual page source, `mdt.1.md` from the mdt project, is a complete example.

## FILE NAME

A manual source is named *name*.*section*.md, e.g. `mdt.1.md`, `mdt-config.5.md` or `foo.3p.md`. The section is a digit from 1 to 9, optionally followed by a suffix of letters and digits. The generated page is written beside the source, with the `.md` extension removed, e.g. `mdt.1`, or with `.gz` appended when **--gzip** is used, e.g. `mdt.1.gz`. Without a file argument, **mdt man** converts every file of the directory matching this pattern; other Markdown files are ignored.

## PAGE LAYOUT

### Title

The page starts with exactly one first level heading, `# NAME(SECTION) — Manual`, written as **.TH** macro. A heading that does not match `NAME(SECTION)` is an error. The date field is left empty.

*NAME*
: Page name shown in header corners, upper case by convention, e.g. `MDT`.

*SECTION*
: Manual section, e.g. `1`; it should match the section from file name, but that is not checked.

*Manual*
: Optional manual name shown in header center, e.g. `User Commands`, after an em dash, en dash or hyphen.

### Footer

A paragraph placed directly after the title is not page text: it is the footer source, shown in the bottom left corner, usually program name and version, e.g. mdt \@VERSION@. **mdt man --set-version** *version* replaces \@VERSION@ tokens with *version*; without this option, tokens are left as they are. Write \\\@VERSION@ for a token that must never be replaced. Tokens are replaced in code blocks and code spans too, where the backslash escape does not work.

For no footer, the title must be followed by a heading; any paragraph in that position is taken as footer.

### Sections

`## HEADING` is a section, **.SH** macro, and `### Heading` is a subsection, **.SS** macro; deeper headings are subsections too. Use the usual sections, upper case, in this order: NAME, SYNOPSIS, DESCRIPTION, COMMANDS, OPTIONS, ENVIRONMENT, FILES, EXIT STATUS, EXAMPLES, SEE ALSO. Only NAME is treated in a special way; the others are free form.

### NAME section

Write one paragraph, `**name** — one line description`; separate several names with commas, e.g. `**mdt**, **mdt-gui** — ...`. Formatting is dropped and the first dash surrounded by spaces, em dash, en dash or hyphen, is written as minus sign. This is the plain *name* \\- *description* form indexed by **mandb**(8) and searched by **apropos**(1) and **whatis**(1).

### SYNOPSIS section

End every line but the last with a backslash or with two spaces, so that each command form stays on its own line. Without the line break, lines are joined into one filled paragraph.

## FONTS

Follow the manual page convention: bold for text typed as is, italic for text the user replaces.

`**text**`
: Bold: commands, options, literal values and other page names, e.g. `**--clean**` or `**mdt**(1)`.

`*text*`
: Italic: arguments, placeholders and file paths, e.g. `*file*` or `*/etc/mdt/defaults.properties*`.

`***text***`
: Bold italic; rarely needed.

`` `text` ``
: Plain roman text, without special font.

Fonts can be mixed without spaces, e.g. `**--language** *lang*[,*lang*...]` or `[*options*]`; the converter picks the matching alternating font macro, e.g. **.BR** or **.RI**.

Dashes are handled by the converter. In bold text every dash is a minus sign, so that options copied from the page work in a shell. In other text, a dash between two letters or digits is a hyphen, e.g. `user-guide`, and other dashes are minus signs. Backslashes are escaped and lines starting with a dot or an apostrophe are protected, so plain text is never taken as a groff request. Non-ASCII characters, e.g. em dash or diacritics, are written as groff Unicode escapes, so the generated page is plain ASCII.

## TAGGED PARAGRAPHS

A term on one line, followed directly by a line starting with colon, is a tagged paragraph, **.TP** macro: the term at left margin and the description indented below it. Use it for commands, options, environment variables, files and examples:

```
**--language** *lang*[,*lang*...]
: Work on these translation languages only. Description may
continue on more source lines.

*/etc/mdt/defaults.properties*
: Installation defaults.
```

The term is the first line only, with no blank line between term and description line. Separate tagged paragraphs with a blank line. A description has a single paragraph; a following paragraph starts at left margin.

## OTHER BLOCKS

Paragraph
: Filled text; source line breaks are not kept and paragraphs are separated by **.PP** macro.

Bullet list
: Indented paragraphs with bullet, **.IP** macro; nested lists are indented further.

Ordered list
: Indented paragraphs numbered from Markdown list start number.

Code block, fenced or indented
: Example, **.EX** and **.EE** macros, indented, with lines kept verbatim; language tag is ignored.

Block quote
: Indented text.

Two columns table
: Tagged paragraphs, first column as term and second as description; header row is not shown.

Three or more columns table
: Table rendered by **tbl**(1) preprocessor: bold header, columns aligned as by Markdown alignment markers, e.g. `:---:`, and the widest column filling the line. Page starts with the `'\" t` line, so that **man**(1) runs the preprocessor.

Link
: Link text followed by URL in angle brackets; only URL if text and URL are the same, e.g. autolink `<https://example.com>`.

Image
: Alternative text only.

HTML and thematic break
: Dropped.

## EXAMPLES

A complete manual page source, `greet.1.md`, for a small command:

```
# GREET(1) — User Commands

greet 1.0.0

## NAME

**greet** — print a greeting

## SYNOPSIS

**greet** [*options*] [*name*...]\
**greet** **--help**

## DESCRIPTION

**greet** prints a greeting for every *name*, or for the
current user if none is given.

## OPTIONS

**-l**, **--language** *lang*
: Greeting language, e.g. `ro`; default `en`.

**-q**, **--quiet**
: Print nothing; exit status tells if names are valid.

## FILES

*~/.config/greet/greetings.conf*
: Custom greetings, one per line.

## EXIT STATUS

| Code | Meaning |
|---|---|
| **0** | Success. |
| **1** | Invalid name. |

## SEE ALSO

**echo**(1)
```

Convert, view and check it:

**mdt man greet.1.md**
: Write `greet.1` beside the source.

**man ./greet.1**
: View the generated page.

**groff -man -ww -z greet.1**
: Report groff warnings, without output.

## SEE ALSO

**mdt**(1), **man**(1), **groff_man**(7), **man-pages**(7)
