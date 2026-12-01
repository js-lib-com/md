Markdown tools
==============

Generate Word documents and Excel workbooks from Markdown sources.

Layout
  bin\mdt.bat   command line launcher
  conf\         configuration on class path: logging and defaults.properties,
                installation defaults for project properties and translation
                settings, e.g. languages and OPENAI_BASE_URL
  lib\          application and library jars

Setup
  Requires Java 17 or newer, from JAVA_HOME or PATH.
  Add the bin directory to PATH to run mdt from any directory.

Usage
  mdt docx [document-dir]        generate Word documents
  mdt xlsx [document-dir]        generate Excel workbook
  mdt translate [document-dir]   translate sources using an OpenAI compatible API
  mdt --help                     general help
  mdt <command> --help           command help, including project properties

Word automation, requires Microsoft Word
  bin\update-fields.ps1 -Path document.docx   update tables of contents and figures
  bin\save-as-pdf.ps1 -Path document.docx     save document as PDF

Extra JVM options can be set with MDT_JAVA_OPTS environment variable.
