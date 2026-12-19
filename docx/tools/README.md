# Converting a Word document into an mdt template

This guide explains how to turn an ordinary `.docx` file, e.g. a corporate letterhead, a report designed in Word or a
downloaded sample, into a template for `mdt docx`. It is written so that a person, or an AI agent with only file and
shell tools, can do the conversion without reading the generator source. Facts below are taken from
`docx/src/main/java/com/jslib/md/docx`; class names are given where a detail matters.

`make_templates.py` in this directory generates the built-in `report`, `minimal`, `academic`, `memo`, `letter`,
`invoice`, `quotation`, `purchase-order`, `delivery-note`, `credit-note`, `proforma-invoice`, `receipt`, `statement`,
`payment-reminder`, `timesheet`, `contract`, `nda`, `minutes`, `proposal`, `status-report`, `release-notes`, `manual`,
`specification`, `business-plan`, `charter`, `risk-register`, `lessons-learned`, `change-request`, `closure-report`,
`schedule`, `stakeholder-register`, `communication-plan`, `agenda`, `budget`, `issue-log`, `quality-plan`, `handover`,
`kickoff`, `retrospective`, `requirements`, `roadmap`, `dashboard`, `resource-plan`, `procurement-plan`, `change-log`,
`decision-log`, `lessons-register`, `assumptions-log`, `dependency-log`, `benefits-register`, `action-log`,
`resource-request`, `test-plan`, `test-report`, `risk-response`, `escalation`, `lessons-workshop`, `engagement-plan`,
`raci`, `executive-status`, `risk-assessment`, `issue-summary`, `change-summary`, `decision-summary`, `lessons-summary`,
`assumptions-summary`, `dependency-summary`, `benefits-summary` and `action-summary` templates from scratch and is a
working reference for every rule below. Every built-in template also needs a sample,
`docx/src/main/resources/samples/<name>/`, with `document.properties` setting every variable of the template and
`document.md` with the content it expects; a test generates every sample and fails on a missing sample or variable.

## How the generator uses a template

`mdt docx` opens the template, replaces variables, then appends the Markdown content. Knowing the exact order explains
most conversion decisions:

1. **Variables are replaced** in every `.xml` and `.rels` part of the package (`DocxTemplate`): `word/document.xml`,
   headers, footers, `docProps/core.xml`, `docProps/app.xml` and so on. Other parts, e.g. images, are copied unchanged.
2. **Styles are resolved** (`DocxStyles`): the generator looks up the styles it needs in `word/styles.xml` and adds
   built-in definitions for missing ones.
3. **Numbering is added** (`DocxNumbering`): new abstract numberings for headings, bullets and ordered lists are added
   to `word/numbering.xml`, created if missing. Existing numberings are left alone.
4. **Content is appended** at the end of the body, just before the final body `<w:sectPr>` (`DocxDocument.appendBlock`).
   Nothing in the template body is removed or moved.
5. **Revisions are added** as rows of the template revisions table, if any (`DocxRevisions`).

Consequences:

- Everything in the template body stays, **before** the generated content: cover page, letterhead, revisions table,
  table of contents. Sample text from the original document must be deleted, or it shows up in every document.
- Nothing can be placed **after** the generated content. A letter closing, a signature block or a back cover cannot be
  in the template; they belong in the Markdown sources.
- Generated content uses page setup, i.e. page size and margins, of the **final** body `<w:sectPr>`; it must have
  `<w:pgSz>`, otherwise generation fails with "Missing page size section properties". Headers and footers of that
  section apply to the generated pages. Landscape pages work as well: table widths follow page width and margins, as in
  the built-in `risk-register`, `stakeholder-register`, `issue-log`, `change-log`, `decision-log`, `lessons-register`,
  `assumptions-log`, `dependency-log`, `benefits-register`, `action-log`, `raci`, `schedule`, `roadmap` and `dashboard`.

## Variables

A variable is `{{name}}` typed anywhere in the document, headers, footers or document properties (File > Info >
Properties). Name is any text without `{`, `}`, `<` and `>`, conventionally dotted lowercase, e.g. `document.title`.

Values come from `document.properties` in the document directory, or `document_<lang>.properties` for translations.
Any property name works, so a template may introduce its own variables, e.g. `recipient.name`. These values are
inferred when not set (`DocumentDefaults`):

| Variable          | Inferred value                                                     |
|-------------------|--------------------------------------------------------------------|
| `document.title`  | Directory name, words capitalized, e.g. `user-guide` to User Guide |
| `document.author` | Author of the newest `revisions.md` row, otherwise OS user name    |
| `document.date`   | Date of the newest `revisions.md` row, otherwise today, ISO format |

Conventional names used by the built-in templates: `document.subtitle`, `document.version`, `document.abstract`,
`company.name`, `company.logotype`, `company.address`, `company.phone`, `company.email`, `company.website`,
`company.registration`, `company.vat`, `company.bank`, `company.iban`, `company.swift`, `recipient.name`,
`recipient.company`, `recipient.address`, `recipient.city`, `recipient.vat`, `letter.place`, `invoice.number`,
`invoice.due`, `invoice.reference`, `invoice.terms`, `quote.number`, `quote.valid`, `quote.reference`, `quote.delivery`,
`quote.terms`, `order.number`, `order.delivery`, `order.reference`, `order.terms`, `shipping.name`, `shipping.address`,
`shipping.city`, `delivery.number`, `delivery.order`, `delivery.reference`, `delivery.carrier`, `delivery.tracking`,
`delivery.packages`, `delivery.weight`, `credit.number`, `credit.invoice`, `credit.reference`, `credit.method`,
`credit.reason`, `recipient.iban`, `proforma.number`, `proforma.valid`, `proforma.reference`, `proforma.terms`,
`receipt.number`, `receipt.invoice`, `receipt.reference`, `receipt.amount`, `receipt.method`, `receipt.transaction`,
`receipt.paid`, `statement.number`, `statement.period`, `statement.account`, `statement.opening`, `statement.invoiced`,
`statement.paid`, `statement.balance`, `reminder.number`, `reminder.invoice`, `reminder.due`, `reminder.amount`,
`reminder.overdue`, `reminder.deadline`, `timesheet.number`, `timesheet.period`, `timesheet.project`,
`timesheet.reference`, `timesheet.consultant`, `timesheet.hours`, `timesheet.rate`, `timesheet.approver`,
`meeting.time`, `meeting.location`, `meeting.chair`, `meeting.attendees`, `meeting.absent`, `meeting.next`,
`meeting.join`, `meeting.papers`, `proposal.number`, `proposal.valid`, `status.number`, `status.period`,
`status.sponsor`, `status.overall`, `status.schedule`, `status.budget`, `status.scope`, `release.build`,
`release.previous`, `release.support`, `spec.id`, `spec.status`, `spec.approver`, `spec.classification`, `plan.period`,
`plan.funding`, `plan.revenue`, `plan.breakeven`, `plan.confidentiality`, `charter.sponsor`, `charter.manager`,
`charter.start`, `charter.end`, `charter.budget`, `charter.status`, `risk.owner`, `risk.review`, `risk.total`,
`risk.high`, `risk.medium`, `risk.low`, `lessons.period`, `lessons.facilitator`, `lessons.participants`,
`lessons.schedule`, `lessons.budget`, `lessons.scope`, `lessons.quality`, `change.number`, `change.project`,
`change.requester`, `change.priority`, `change.status`, `change.schedule`, `change.cost`, `change.scope`, `change.risk`,
`closure.sponsor`, `closure.manager`, `closure.acceptance`, `closure.finish.planned`, `closure.finish.actual`,
`closure.budget.planned`, `closure.budget.actual`, `closure.scope.planned`, `closure.scope.actual`, `schedule.manager`,
`schedule.baseline`, `schedule.start`, `schedule.finish`, `schedule.progress`, `schedule.milestone`,
`stakeholder.owner`, `stakeholder.review`, `stakeholder.manage`, `stakeholder.satisfy`, `stakeholder.inform`,
`stakeholder.monitor`, `comms.owner`, `comms.approver`, `comms.distribution`, `comms.review`, `budget.owner`,
`budget.sponsor`, `budget.period`, `budget.currency`, `budget.total`, `budget.actual`, `budget.forecast`,
`budget.variance`, `issue.owner`, `issue.review`, `issue.open`, `issue.high`, `issue.overdue`, `issue.closed`,
`quality.owner`, `quality.approver`, `quality.standards`, `quality.review`, `quality.tests`, `quality.defects`,
`quality.availability`, `quality.satisfaction`, `handover.from`, `handover.to`, `handover.date`, `handover.service`,
`handover.warranty`, `kickoff.time`, `kickoff.location`, `kickoff.sponsor`, `kickoff.manager`, `kickoff.start`,
`kickoff.finish`, `kickoff.budget`, `kickoff.team`, `retro.period`, `retro.facilitator`, `retro.participants`,
`retro.goal`, `retro.committed`, `retro.completed`, `retro.velocity`, `retro.mood`, `req.owner`, `req.sponsor`,
`req.status`, `req.must`, `req.should`, `req.could`, `req.wont`, `roadmap.owner`, `roadmap.horizon`, `roadmap.now`,
`roadmap.next`, `roadmap.later`, `dash.period`, `dash.manager`, `dash.overall`, `dash.schedule`, `dash.budget`,
`dash.scope`, `dash.progress`, `dash.spent`, `dash.risks`, `dash.issues`, `resource.owner`, `resource.period`,
`resource.people`, `resource.fte`, `resource.internal`, `resource.external`, `procure.owner`, `procure.approver`,
`procure.policy`, `procure.review`, `procure.packages`, `procure.value`, `procure.contracted`, `procure.open`,
`changes.owner`, `changes.board`, `changes.review`, `changes.raised`, `changes.approved`, `changes.rejected`,
`changes.pending`, `decisions.owner`, `decisions.body`, `decisions.review`, `decisions.decided`, `decisions.pending`,
`decisions.overdue`, `decisions.revisited`, `lessons.owner`, `lessons.review`, `lessons.logged`, `lessons.applied`,
`lessons.open`, `lessons.shared`, `assumptions.owner`, `assumptions.review`, `assumptions.logged`,
`assumptions.validated`, `assumptions.open`, `assumptions.invalid`, `dependencies.owner`, `dependencies.review`,
`dependencies.tracked`, `dependencies.met`, `dependencies.risk`, `dependencies.late`, `benefits.owner`,
`benefits.review`, `benefits.count`, `benefits.expected`, `benefits.realized`, `benefits.risk`, `actions.owner`,
`actions.review`, `actions.open`, `actions.due`, `actions.overdue`, `actions.done`, `request.number`, `request.project`,
`request.requester`, `request.manager`, `request.priority`, `request.status`, `request.people`, `request.allocation`,
`request.start`, `request.end`, `test.owner`, `test.release`, `test.environment`, `test.cases`, `test.cycles`,
`test.start`, `test.finish`, `test.recommendation`, `test.passed`, `test.failed`, `test.blocked`, `test.defects`,
`response.owner`, `response.approver`, `response.review`, `response.contingency`, `response.avoid`, `response.mitigate`,
`response.transfer`, `response.accept`, `escalation.number`, `escalation.project`, `escalation.raiser`, `escalation.to`,
`escalation.severity`, `escalation.due`, `escalation.ask`, `escalation.issue`, `escalation.since`,
`escalation.schedule`, `escalation.cost`, `workshop.time`, `workshop.location`, `workshop.facilitator`,
`workshop.participants`, `workshop.goal`, `workshop.duration`, `workshop.people`, `workshop.topics`, `workshop.output`,
`engagement.owner`, `engagement.approver`, `engagement.register`, `engagement.review`, `engagement.stakeholders`,
`engagement.target`, `engagement.gaps`, `engagement.resistant`, `raci.owner`, `raci.approver`, `raci.review`,
`executive.period`, `executive.sponsor`, `executive.manager`, `executive.overall`, `executive.trend`,
`executive.summary`, `executive.complete`, `executive.spent`, `executive.forecast`, `executive.golive`,
`assessment.owner`, `assessment.scope`, `assessment.appetite`, `assessment.review`, `assessment.assessed`,
`assessment.above`, `assessment.highest`, `assessment.new`, `summary.period`, `summary.owner`, `summary.log`,
`summary.opened`, `summary.closed`, `summary.net`, `summary.open`, `summary.week`, `summary.month`, `summary.quarter`,
`summary.older`, `changes.period`, `changes.log`, `changes.cost`, `changes.schedule`, `changes.used`, `changes.left`,
`decisions.period`, `decisions.log`, `decisions.days`, `decisions.oldest`, `decisions.ontime`, `decisions.escalated`,
`lessons.period`, `lessons.log`, `lessons.reused`, `lessons.repeats`, `lessons.cost`, `lessons.time`,
`assumptions.period`, `assumptions.log`, `assumptions.due`, `assumptions.overdue`, `assumptions.high`,
`assumptions.became`, `dependencies.period`, `dependencies.log`, `dependencies.incoming`, `dependencies.outgoing`,
`dependencies.due`, `dependencies.ontime`, `benefits.period`, `benefits.log`, `benefits.share`, `benefits.measured`,
`benefits.ontrack`, `actions.period`, `actions.log`, `actions.raised`, `actions.closed`, `actions.ontime`,
`actions.oldest`, `actions.days`, `contract.number`, `contract.place`, `contract.party1`, `contract.party2`,
`company.representative`, `company.role`, `recipient.registration`, `recipient.role`, `nda.purpose`, `nda.effective`,
`nda.term`. Reuse them when they fit, so that existing `document.properties` files work with the new template.

### Missing values hide their text element

A variable without value, missing or blank, empties the **whole WordprocessingML text element** (`<w:t>`) holding it,
static text included. This is how optional labels disappear with their values, and it is the main design tool:

```xml
<!-- "Version 1.2", or nothing at all when document.version is not set -->
<w:r><w:t>Version {{document.version}}</w:t></w:r>

<!-- "Jane · 2026-12-15 · Version 1.2"; every separator travels with the value after it -->
<w:r><w:t>{{document.author}}</w:t></w:r>
<w:r><w:t xml:space="preserve"> · {{document.date}}</w:t></w:r>
<w:r><w:t xml:space="preserve"> · Version {{document.version}}</w:t></w:r>
```

Rules that follow:

- Put a label and its value in the same run, and therefore the same `<w:t>`, when the label must vanish with the value.
- Put independent values in **separate runs**; two variables in one `<w:t>` both disappear if either is missing.
- To keep a label visible regardless, e.g. a bold "From:" label, give it its own run.
- The emptied element leaves its paragraph in place: a paragraph holding only a missing variable becomes an empty
  line. There is no way to remove the paragraph itself, so prefer optional values inline, with separators, over one
  paragraph per optional value, unless the values are normally all set, e.g. an address block.
- Any leading or trailing space in a `<w:t>` needs `xml:space="preserve"`.
- Outside `<w:t>`, e.g. in `docProps/core.xml` or a field instruction, a missing variable is just replaced by empty
  text.
- Values are XML escaped, so `&` or `<` in a property are safe. A value is plain text: a newline in a property value
  does not create a line break.

Missing variables are logged once per document as a warning, e.g. `Missing values for template variables, left empty:
document.subtitle`; this is normal for optional variables.

### Variables split by Word

Word often stores typed text in several runs, e.g. after spell checking, editing sessions (`w:rsidR`) or formatting
changes: `{{document.` in one run and `title}}` in the next. The generator merges a variable split over runs of the
**same paragraph** back into the run holding its first character, keeping that run formatting. A variable split over
paragraphs is not replaced and is logged as "Malformed template variable". When editing XML directly, write each
variable in a single run anyway; it makes the result predictable.

## Styles

Generated content refers to these styles. Each is resolved to the template style with the same ID, otherwise to the
template style with the same **built-in name**, case insensitive, otherwise a built-in definition is added. Matching by
name is what makes templates saved by localized Word work, e.g. Romanian `Titlu1` style ID with `heading 1` name.

| Generated content              | Style ID               | Built-in name (`w:name`)  | Type      |
|--------------------------------|------------------------|---------------------------|-----------|
| Headings `#` to `######`       | `Heading1`..`Heading6` | `heading 1`..`heading 6`  | paragraph |
| List items                     | `ListParagraph`        | `List Paragraph`          | paragraph |
| Code block lines               | `NoSpacing`            | `No Spacing`              | paragraph |
| Block quote paragraphs         | `IntenseQuote`         | `Intense Quote`           | paragraph |
| Inline code                    | `QuoteChar`            | `Quote Char`              | character |
| None, see note below           | `Quote`                | `Quote`                   | paragraph |
| Links, if `link.enabled=true`  | `Hyperlink`            | `Hyperlink`               | character |
| Tables                         | `LightShading-Accent1` | `Light Shading Accent 1`  | table     |
| Body paragraphs                | none                   | default paragraph style   | paragraph |

Notes:

- `Quote` paragraph style is not applied to generated content; it is only used to find `Quote Char`, through its
  `<w:link>`, since linked character styles are custom styles with localized names. Despite its name, `Quote Char`
  styles inline code, so give it a look that reads as code, e.g. a muted color or a monospace font.
- Body paragraphs get no style, so they use the default paragraph style, `w:default="1"`, usually `Normal`.
- **Restyling these styles is how a template changes the look of generated content**: fonts, colors and spacing of
  headings, the table style borders and shading, and so on. The template table style name must stay
  `Light Shading Accent 1` even if it looks nothing like it.
- **Page breaks between chapters come from `heading 1` style**: if it has `<w:pageBreakBefore/>` (Word *Page break
  before*, Paragraph, Line and Page Breaks), every top level heading except the first one starts on a new page; the
  first one gets a direct `<w:pageBreakBefore w:val="0"/>` override, so it stays on the page of preceding template
  content. Without the property top level headings follow each other, as in the built-in `proposal`, `status-report`,
  `executive-status`, `dashboard`, `charter`, `requirements`, `kickoff`, `schedule`, `roadmap`, `risk-register`,
  `risk-assessment`, `risk-response`, `stakeholder-register`, `issue-log`, `issue-summary`, `escalation`, `change-log`,
  `change-summary`, `decision-log`, `decision-summary`, `lessons-register`, `lessons-summary`, `assumptions-log`,
  `assumptions-summary`, `dependency-log`, `dependency-summary`, `benefits-register`, `benefits-summary`, `action-log`,
  `action-summary`, `raci`, `communication-plan`, `budget`, `resource-plan`, `resource-request`, `procurement-plan`,
  `quality-plan`, `test-plan`, `test-report`, `change-request`, `lessons-learned`, `lessons-workshop`,
  `engagement-plan`, `retrospective`, `closure-report`, `handover`, `release-notes`, `minimal`, `academic`, `memo`,
  `agenda`, `minutes`, `contract` and `nda` templates. Keep the property of the source document unless asked otherwise.
- Generated tables use `tblLook` `04A0`: the table style `firstRow` and `firstCol` conditional formats apply, banded
  rows too; there is no last row or last column formatting.
- Table columns width is computed from text length and the font size of the default paragraph style, or document
  defaults, so set a realistic `w:sz` there.
- Code blocks set font Consolas, 8 pt, blue color and a left border directly on runs and paragraphs; only spacing comes
  from `No Spacing`. Keep `No Spacing` without big spacing or font sizes.
- Headings are numbered `1`, `1.1`, `1.1.1` by the generator, with numbering attached to each heading paragraph, not to
  heading styles. A template heading style with its own `<w:numPr>` is overridden for generated headings; avoid it
  anyway. The exception is numbering instance 0, `<w:numPr><w:numId w:val="0"/></w:numPr>`, which Word writes when
  numbering is removed from a style: on `heading 1`, it turns heading numbers off for the whole document, e.g. for a CV.
  Heading indentation comes from the heading styles.
- Figure captions are plain body paragraphs, `Figure N - description`; the label comes from the `figure.label`
  property.
- Titles in the template body, e.g. "Document Revisions" or "Contents", should use `Title` or a custom style, **not**
  `heading N`, otherwise they appear in the table of contents.

## Revisions table

Rows of `revisions.md` are appended to the template table whose Alt Text title is `revisions`, case insensitive:
Word Table Properties > Alt Text > Title, stored as `<w:tblCaption w:val="revisions"/>` in `<w:tblPr>`. If no body
table has any caption, the **second** body table is used, for templates derived from the old built-in one; if tables
have captions but none is `revisions`, or there is no such table, revisions are ignored with a warning.

The table must have exactly one row, the header, e.g. Author | Date | Description; new rows get as many cells as the
first row and plain text from `revisions.md` cells. Use a table style with a `firstRow` format for the header and mark
the row as repeating header (`<w:tblHeader/>`) if the table may span pages. A template for letters or memos simply has
no revisions table.

Layout tables, e.g. a two column header with seller and invoice number, are body tables too. In a template without
captions, the second of them would receive revision rows. Give every layout table an Alt Text title, any value but
`revisions`, as `invoice` does with `invoice header` and `invoice parties`; with captioned tables, only the one titled
`revisions` is ever used.

## Table of contents

A table of contents is a `TOC` field. Word fills it only when fields are updated, e.g. by `bin/update-fields.ps1`
or manually. Wrap the title and the field in a Table of Contents content control, as Word does when inserting one from
References, otherwise Word does not show the **Update Table** button when the table is selected:

```xml
<w:sdt>
  <w:sdtPr><w:id w:val="1867510392"/>
    <w:docPartObj><w:docPartGallery w:val="Table of Contents"/><w:docPartUnique/></w:docPartObj>
  </w:sdtPr>
  <w:sdtContent>
    <w:p><w:pPr><w:pStyle w:val="Title"/></w:pPr><w:r><w:t>Contents</w:t></w:r></w:p>
    <w:p><w:pPr><w:pStyle w:val="TOC1"/></w:pPr>
      <w:r><w:fldChar w:fldCharType="begin"/></w:r>
      <w:r><w:instrText xml:space="preserve"> TOC \o "1-3" \h \z \u </w:instrText></w:r>
      <w:r><w:fldChar w:fldCharType="separate"/></w:r>
      <w:r><w:t>Update fields to build the table of contents.</w:t></w:r>
      <w:r><w:fldChar w:fldCharType="end"/></w:r>
    </w:p>
  </w:sdtContent>
</w:sdt>
```

End it with a page break paragraph, `<w:p><w:r><w:br w:type="page"/></w:r></w:p>`, if content must start on a new page.

## Conversion procedure

### 1. Inspect the source document

A `.docx` file is a zip archive. Unpack it into an empty working directory:

```sh
mkdir work && cd work && unzip -q ../source.docx
```

Relevant parts: `word/document.xml` body, `word/styles.xml`, `word/header*.xml` and `word/footer*.xml`,
`word/_rels/document.xml.rels` linking them, `word/numbering.xml`, `docProps/core.xml` document properties and
`[Content_Types].xml`. Check the final `<w:sectPr>` of the body for page size, margins, `<w:titlePg/>` and header and
footer references.

### 2. Decide what stays

Keep what should appear in every document before the content: cover page, letterhead, logos, address block, revisions
table, table of contents, plus headers, footers and page setup. Delete sample body text, sample headings, sample
tables and sample images; delete their image relationships too, or leave them, since unused parts are harmless.

When the document has several sections, the template body may keep earlier sections, e.g. a cover page section with
different margins, ending with a paragraph holding a `<w:sectPr>` in its `<w:pPr>`; generated content always goes into
the last section.

### 3. Replace sample values with variables

Replace each sample value, e.g. "Annual Report 2024", "John Smith", "Version 3", with a variable, following the rules
of [Missing values hide their text element](#missing-values-hide-their-text-element):

- one `<w:t>` per independent value, label and separator included in the same `<w:t>` as their value;
- set `docProps/core.xml` `dc:title`, `dc:subject` and `dc:creator` to `{{document.title}}`, `{{document.subtitle}}`
  and `{{document.author}}`, so that File > Info shows document values;
- **content controls bound to document properties**, e.g. Word cover page title placeholders, have `<w:dataBinding>`
  in their `<w:sdtPr>`; Word rewrites their text from the bound property on open. Either unwrap them, keeping the
  paragraphs of `<w:sdtContent>`, or remove `<w:dataBinding>` and put the variable in the content; delete
  `<w:showingPlcHdr/>` too, otherwise Word displays the text as a gray placeholder;
- `DOCPROPERTY`, `TITLE` or `AUTHOR` fields show stale values until fields are updated; replace them with variables.

### 4. Adapt styles

In `word/styles.xml`, check every style of the [Styles](#styles) table:

- present: restyle it to match the template design if needed;
- missing: either add it, to control its look, or leave it to the generator built-in definition, which uses Office
  2007 blue colors and may clash with the design.

Make sure the default paragraph style has a font size, see table column widths above, and that `Light Shading Accent
1` fits the design: it styles **every** Markdown table.

### 5. Clean up

- `<w:proofErr/>`, bookmarks and `<w:lastRenderedPageBreak/>` between the runs of a variable are harmless: merging
  only looks at text elements of the paragraph. They can still be removed for readable XML.
- Remove comments, tracked changes (`<w:ins>`, `<w:del>`) and the `word/comments.xml` part with its relationship and
  content type override, if any.
- `customXml` parts and `rsid` attributes are harmless and may stay.

### 6. Repack

Zip the directory content, not the directory itself, with `[Content_Types].xml` at archive root. Python, standard
library only, gives a predictable archive on any platform:

```python
import pathlib, zipfile
src = pathlib.Path('work')
with zipfile.ZipFile('my-template.docx', 'w', zipfile.ZIP_DEFLATED) as docx:
    for path in sorted(src.rglob('*')):
        if path.is_file():
            docx.write(path, path.relative_to(src).as_posix())
```

Every XML part must stay well formed; parse each part, e.g. with `xml.dom.minidom.parseString`, before repacking.

### 7. Test

Create a sample document directory with `document.properties` setting every variable the template uses, a
`document.md` with every construct the template styles must handle, and optionally `revisions.md`:

```markdown
# Heading one

Body text with **bold**, *italic*, `inline code` and a [link](https://example.com).

## Heading two

- bullet
  - nested bullet

1. ordered item

> Block quote.

| Column A | Column B |
|----------|----------|
| value    | value    |

    code block line
```

```properties
docx.template=../my-template.docx
document.title=Sample
document.subtitle=Subtitle
document.version=1.0
company.name=Acme
```

Then generate, update fields and look at the result:

```sh
mdt docx -v               # -v logs style resolution: "Use template style Titlu1 for Heading1", "Add style ..."
update-fields.ps1 -Path document.docx      # Windows with Word: fill table of contents
save-as-pdf.ps1 -Path document.docx        # Windows with Word: PDF to inspect page by page
```

Check: no `{{` left in the output, no "Malformed template variable" warning, optional labels vanish when their
variables are removed from `document.properties`, generated headings, lists, quotes and tables match the design, and
headers and footers show on the right pages. Generate once more with all optional variables removed to see the
minimal case.

## Installing the template

- **Installation template**: copy it to `conf/templates/<name>.docx` of the command line distribution, or
  `/etc/mdt/templates` on Debian; select it with `docx.template=<name>` or `mdt docx -t <name>`. A file there replaces
  the built-in template with the same name. `mdt docx --list-templates` shows it under user defined templates.
- **Document template**: keep it beside documents and select it by path, e.g. `docx.template=../templates/x.docx`;
  any value with a path separator or `.docx` extension is a path, relative to the document directory.
- **Built-in template**: add `docx/src/main/resources/templates/<name>.docx`, add `<name> = description` to
  `docx/src/main/resources/docx-templates.properties` (a test checks both match); the description says what the document
  is, when to use it and what it shows, e.g. `Invoice, to bill a customer for goods or services: seller, number, dates,
  bill to and payment details`. A sample in `docx/src/main/resources/samples/<name>/` starts `document.md` with an HTML
  comment in three parts: `Use when:`, `Value:` and `Structure:`. Then add the name to the template list of
  `DocxGeneratorTest`, and document it in the README Word templates table, `cli/src/main/resources/help/docx.txt`,
  `deb/src/deb/man/mdt.1.md` and `cli/src/dist/conf/templates/README.txt`. A template built from code belongs in
  `make_templates.py`; run `python docx/tools/make_templates.py` to regenerate. Template names are letters, digits, `-`
  and `_`.
