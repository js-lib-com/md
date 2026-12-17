Markdown tools
==============

Generate Word documents and Excel workbooks from Markdown sources.

Layout
  bin\mdt.bat   command line launcher
  conf\         configuration on class path: logging and defaults.properties,
                installation defaults for project properties and translation
                settings, e.g. languages and OPENAI_BASE_URL; templates\ holds
                named Word templates, e.g. templates\report.docx used by
                'mdt docx -t report' or docx.template=report
  lib\          application and library jars

Setup
  Requires Java 17 or newer, from JAVA_HOME or PATH.
  Add the bin directory to PATH to run mdt from any directory.

Usage
  mdt docx [working-dir]         generate Word documents
  mdt xlsx [working-dir]         generate Excel workbook
  mdt translate [working-dir]    translate sources using an OpenAI compatible API
  mdt docx -R, --recursive [working-dir]
                                 run on every document directory under working-dir
  mdt docx -c, --clean [working-dir]
                                 delete generated Word documents; also for
                                 xlsx and translate, that deletes translations
  mdt translate -l, --language ro
                                 translate to listed languages only; also for
                                 docx and xlsx
  mdt -h, --help                 general help
  mdt <command> --help           command help, including project properties

Word automation, requires Microsoft Word
  bin\update-fields.ps1 -Path document.docx   update tables of contents and figures
  bin\save-as-pdf.ps1 -Path document.docx     save document as PDF

Extra JVM options can be set with MDT_JAVA_OPTS environment variable.
