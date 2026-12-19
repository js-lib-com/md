# Markdown tools

Command line tools, `mdt`, that generate Word documents and Excel workbooks from Markdown sources and translate
document sources using an OpenAI compatible chat completions API.

```
mdt docx [working-dir]         generate Word documents, one per language
mdt xlsx [working-dir]         generate Excel workbooks from Markdown tables, one per language
mdt translate [working-dir]    translate document sources
mdt translate <file>           translate a single source file, e.g. chapters/01-intro.md
mdt man [-z] [dir|file]        generate Linux manual pages from Markdown, e.g. mdt.1.md to mdt.1 or mdt.1.gz;
                               -z, --gzip writes gzipped pages; -s, --set-version <version> appends
                               version to page footer, e.g. mdt man -z -s 1.2.0 mdt.1.md
mdt <command> --help           command help, including project properties; also -h
mdt update                     translate then generate Word documents, recursively, from current directory
```

`mdt update`, with no other arguments, is a launcher shortcut for `mdt --recursive translate` followed by
`mdt --recursive docx`; docx is not run if translate fails. It is implemented by `bin/mdt.bat`, so it is not listed by
`mdt --help` and is available on Windows only.

## Modules

| Module      | Content                                                                                              |
|-------------|------------------------------------------------------------------------------------------------------|
| `commons`   | Shared by all commands: project properties, document directory layout, Markdown parser, inline HTML. |
| `docx`      | Word generator: Markdown visitor writing WordprocessingML into a DOCX template.                      |
| `xlsx`      | Excel generator: Markdown tables written as SpreadsheetML sheets, one per Markdown file.              |
| `translate` | Translator of document sources, using an OpenAI compatible API, e.g. a local llama.cpp server.       |
| `man`       | Linux manual pages: Markdown to groff man macros, optionally gzipped; format in mdt-man-format(7).   |
| `cli`       | `mdt` command line entry point and distribution: launcher, Word automation scripts, logging config.  |

Generators write OOXML directly; Apache POI is used only by tests, to read back generated files.

## Document directory

```
document-dir/
  document.properties    optional document properties, e.g. document.title, document.author, and project
                         properties, e.g. file.name, source.dir, source.files, language
  revisions.md           optional revisions table
  document.md            document source, if neither source.dir nor source.files is set;
                         if missing, all *.md files are merged in natural file name order
  <source.dir>/*.md      chapter sources, merged in natural file name order, if source.dir is set
  <source.files>         chapter sources, merged in listed order, relative to source.dir if set
  *_<lang>.*             translations, e.g. document_ro.md, revisions_ro.md, document_ro.properties
```

All files are optional: `mdt docx` run in a directory with only Markdown files merges them into one document.

With `--recursive` or `-R`, e.g. `mdt docx --recursive docs` or `mdt docx -R docs`, the command scans the subdirectories
tree and runs on every document directory found: a directory with `document.properties` or at least one `*.md` file.
Subdirectories of a document directory are not scanned further, since they belong to it, e.g. `source.dir` or images;
the scan continues with its siblings. The scanned directory itself is never a document, only a container of documents,
so its own files, e.g. `README.md` or `CLAUDE.md`, are ignored; run without `--recursive` to process it. Hidden
directories and symbolic links are skipped. A failed document does not stop the others; exit code is 1 if any document
failed.

With `--clean` or `-c`, e.g. `mdt docx --clean` or `mdt docx -R -c docs`, a command deletes the files it would
generate instead of generating them: `docx` deletes `<file.name>.docx` and `<file.name>_<lang>.docx`, `xlsx` deletes
`<file.name>.xlsx` and `<file.name>_<lang>.xlsx` and `translate` deletes translations, e.g. `document_ro.md`, `revisions_ro.md` and
`document_ro.properties`. Translations are generated, not meant to be edited manually. Other files, including English
sources, are never deleted.

`translate`, with or without `--recursive`, translates a source only if its translation does not exist or the source was
modified after the translation was written, compared by file last modified time; up to date translations are left
untouched. Run `translate --clean` first to translate everything again.

With `--language` or `-l`, e.g. `mdt translate --language ro` or `mdt docx -c -l ro,de`, `docx`, `xlsx` and
`translate` work only on the listed translation languages; `docx` and `xlsx` skip the default language document. Listed languages must be in the
`language` project property, since it is needed to tell translations, e.g. `01-intro_ro.md`, apart from chapters.

`commons/src/main/java/com/jslib/md/DocumentSources.java` is the single place that resolves these files. See
`mdt docx --help`, `mdt xlsx --help` and `mdt translate --help` for the properties every command uses.

## Defaults

Word documents get these values when the document properties do not set them; every inferred value is logged.

| Document property  | Default                                                                         |
|--------------------|---------------------------------------------------------------------------------|
| `document.title`   | Directory name, words capitalized, e.g. `user-guide` to "User Guide"            |
| `document.author`  | Author of the newest, i.e. last, revisions row, otherwise operating system user |
| `document.date`    | Date of the newest revisions row, otherwise today, as ISO date                  |
| other variables    | Empty; e.g. `document.version`, `document.subtitle`, `company.name`             |

A template text with a variable without value, missing or blank, is hidden together with its label, e.g. the title page
`Version` label when `document.version` is not set, or the footer subtitle dash when `document.subtitle` is not set.
Excel workbooks do not infer document properties: without author the workbook creator is `mdt`, and without an ISO
`document.date` the creation time is the generation time.

| Project property         | Default                                                                          |
|--------------------------|----------------------------------------------------------------------------------|
| `file.name`              | `document`                                                                       |
| `source.dir`             | Not set: `document.md`, or all `*.md` files from document directory              |
| `source.files`           | Not set: files merged in natural file name order, e.g. `2-x.md` before `10-x.md` |
| `language`               | None; documents and workbooks are generated only for translated languages        |
| `table.auto.fit`         | `true`: columns width computed for minimal table height; set `false` to disable  |
| `table.column.min.width` | 10, in percent; not applied to columns with shorter text, e.g. indices           |
| `image.shadow`           | `false`                                                                          |
| `link.enabled`           | `false`                                                                          |
| `xlsx.table.width`       | 100 characters                                                                   |
| `docx.template`          | Built-in template; see [Word templates](#word-templates)                         |

Project properties are set in `document.properties`, beside document properties. They are read only from the default
language file and are left out of translations, so `document_<lang>.properties` holds only translated document
properties.

A Markdown table header row repeats on every page the table spans and stays on the same page as the first body row, so
a page break never leaves it alone at page bottom. A document ending with a table that fills the last page gets no
trailing blank page: the empty paragraph Word requires after the table is hidden.

## Word templates

`docx.template` project property, or `--template` / `-t` option, selects the Word template:

- a name, e.g. `acme`, loads `conf/templates/acme.docx` from the installation, or a built-in template; an
  installation template replaces the built-in one with the same name;
- a value with a path separator or `.docx` extension is a file path, relative to the document directory, e.g.
  `docx.template=../templates/acme.docx`.

Set `docx.template` in `conf/defaults.properties` to change the template for all documents of an installation.

Built-in templates, all A4 except `hello-world`, which is US Letter:

| Template               | Look                                                                                                        | Revisions table |
|------------------------|-------------------------------------------------------------------------------------------------------------|-----------------|
| `default`              | Cover page with title block, revisions table and table of contents; company header, page footer             | yes             |
| `report`               | Teal business report: cover page, revisions, table of contents; running header, page X of Y                 | yes             |
| `manual`               | User manual: cover, table of contents, chapters on new pages, chapter title in header; note boxes           | no              |
| `specification`        | Technical specification: cover with document control table, revisions, table of contents                    | yes             |
| `requirements`         | Business requirements: owner, sponsor, status and must, should, could and won't have tiles                  | no              |
| `business-plan`        | Business plan: cover with plan period, key figure tiles and contacts, table of contents                     | no              |
| `business-case`        | Business case: facts table, recommendation box and cost, benefit a year, payback and NPV tiles              | no              |
| `proposal`             | Project proposal: cover with prepared for and by, number and validity; running header, page X of Y          | no              |
| `statement-of-work`    | Statement of work: client and supplier facts table and start, end, price and pricing tiles                  | no              |
| `status-report`        | Project status report: details block and overall, schedule, budget and scope status tiles                   | no              |
| `status-update`        | Weekly team status update: period, from, to, overall status and in short box; unnumbered headings           | no              |
| `executive-status`     | Executive status report: period, overall status and trend, summary box and key figure tiles                 | no              |
| `dashboard`            | Status dashboard on landscape pages: dark header band, status tiles and figure tiles                        | no              |
| `charter`              | Project charter: title block and project facts table with sponsor, manager, dates and budget                | no              |
| `project-plan`         | Project management plan: plan facts table and table of contents on first page; running header               | no              |
| `kickoff`              | Project kickoff: title banner, meeting details and start, finish, budget and team tiles                     | no              |
| `schedule`             | Project schedule on landscape pages: details and start, finish, progress and milestone tiles                | no              |
| `wbs`                  | Work breakdown structure on landscape pages: details and work package, effort, budget and deliverable tiles | no              |
| `roadmap`              | Project roadmap on landscape pages: details line and now, next and later horizon blocks                     | no              |
| `risk-register`        | Risk register on landscape pages: owner, review date and high, medium and low risk tiles                    | no              |
| `risk-assessment`      | Risk assessment: facts table with risk appetite, assessment tiles and scoring matrix                        | no              |
| `risk-response`        | Risk response plan: details with contingency, avoid, mitigate, transfer and accept tiles                    | no              |
| `risk-summary`         | Risk register summary: period, details, risk flow tiles and exposure tiles                                  | no              |
| `stakeholder-register` | Stakeholder register on landscape pages: owner, review date and power and interest grid tiles               | no              |
| `engagement-plan`      | Stakeholder engagement plan: facts table, gap tiles and engagement levels legend                            | no              |
| `issue-log`            | Issue log on landscape pages: owner, review date and open, high priority, overdue and closed tiles          | no              |
| `issue-summary`        | Issue log summary: period, details, issue flow tiles and age of open issues strip                           | no              |
| `escalation`           | Issue escalation: number on the label line, facts table, decision needed box and impact tiles               | no              |
| `change-log`           | Change log on landscape pages: details beside raised, approved, rejected and pending change tiles           | no              |
| `change-summary`       | Change summary: period, details, change flow tiles and approved impact and contingency tiles                | no              |
| `decision-log`         | Decision log on landscape pages: details beside decided, pending, overdue and revisited tiles               | no              |
| `decision-summary`     | Decision summary: period, details, decision flow tiles and decision speed tiles                             | no              |
| `lessons-register`     | Lessons register on landscape pages: details beside logged, applied, open and shared tiles                  | no              |
| `lessons-summary`      | Lessons learned summary: period, details, lessons flow tiles and value of lessons tiles                     | no              |
| `assumptions-log`      | Assumptions log on landscape pages: details beside logged, validated, open and invalid tiles                | no              |
| `assumptions-summary`  | Assumptions log summary: period, details, assumptions flow tiles and validation tiles                       | no              |
| `dependency-log`       | Dependency log on landscape pages: details beside tracked, met, at risk and late tiles                      | no              |
| `dependency-summary`   | Dependency log summary: period, details, status tiles and direction and timing tiles                        | no              |
| `benefits-register`    | Benefits register on landscape pages: details beside benefits, expected and realized a year, at risk tiles  | no              |
| `benefits-summary`     | Benefits register summary: period, details, value tiles and realization tiles                               | no              |
| `action-log`           | Action log on landscape pages: details beside open, due this week, overdue and done tiles                   | no              |
| `action-summary`       | Action log summary: period, details, action flow tiles and follow-through tiles                             | no              |
| `raci`                 | RACI matrix on landscape pages: details beside the responsible, accountable, consulted, informed legend     | no              |
| `communication-plan`   | Communication plan: owner, approval, distribution and next review facts table                               | no              |
| `budget`               | Project budget: owner, period and currency, approved budget, actual, forecast and variance tiles            | no              |
| `resource-plan`        | Project resource plan: title block with accent bar, people, peak FTE, internal and external effort tiles    | no              |
| `resource-request`     | Resource request: number on the label line, request facts table, people, allocation, start and end tiles    | no              |
| `procurement-plan`     | Project procurement plan: details beside packages, estimated value, contracted value and open tenders tiles | no              |
| `quality-plan`         | Project quality plan: owner, approval, standards facts table and quality target tiles                       | no              |
| `test-plan`            | Project test plan: details, test cases, cycles, start and finish tiles with a left bar                      | no              |
| `test-report`          | Project test report: details with recommendation, passed, failed, blocked and open defects tiles            | no              |
| `change-request`       | Change request: request facts table and schedule, cost, scope and risk impact tiles                         | no              |
| `phase-gate`           | Phase gate review: gate facts table, gate decision box and readiness tiles                                  | no              |
| `lessons-learned`      | Lessons learned: review details and schedule, budget, scope and quality outcome tiles                       | no              |
| `lessons-workshop`     | Lessons learned workshop: details beside a goal box, duration, participants, topics and output tiles        | no              |
| `retrospective`        | Sprint retrospective: period, facilitator, sprint goal and committed, completed, velocity and mood tiles    | no              |
| `closure-report`       | Project closure report: closure facts and planned versus actual finish, budget and scope                    | no              |
| `handover`             | Project handover: from and to parties with arrow, handover date, service and warranty end                   | no              |
| `release-notes`        | Release notes: product, version, release date, build, previous version and support end                      | no              |
| `incident-report`      | Incident report: incident facts table, impact box and duration, users, detection and actions tiles          | no              |
| `minimal`              | No cover: compact title, subtitle and author, date, version line; centered page number                      | no              |
| `academic`             | Serif, justified paper: centered title, author, company, date and abstract; small caps headings             | no              |
| `letter`               | Business letter: letterhead, recipient address, place and date, subject; continuation header                | no              |
| `invoice`              | Invoice: seller, number, dates and reference; bill to and payment details; items as Markdown                | no              |
| `proforma-invoice`     | Proforma invoice: invoice with validity date and not a tax invoice notice                                   | no              |
| `memo`                 | Memorandum header with from, date and subject lines; company and page X / Y footer                          | no              |
| `policy`               | Company policy: policy facts table with owner, approver, effective date and review; policy statement box    | no              |
| `sop`                  | Standard operating procedure: SOP facts table, purpose box and trigger, performer, time and frequency tiles | no              |
| `job-description`      | Job description: job facts table, role purpose box and salary, hours, start and apply by tiles              | no              |
| `press-release`        | Press release: release line beside media contact, headline, subheadline and dateline                        | no              |
| `cv`                   | Curriculum vitae: name and headline beside contact lines, profile box, unnumbered headings with a rule      | no              |
| `newsletter`           | Newsletter: masthead banner with name, issue and period; in this issue box; unnumbered articles with a rule | no              |
| `certificate`          | Certificate on a landscape page with double border: issuer, title, recipient, course and two signatures     | no              |
| `agenda`               | Meeting agenda: date and time block beside location, join link, chair, attendees and papers due             | no              |
| `minutes`              | Meeting minutes: meeting name, details block with date, chair, attendees, next meeting; agenda flows        | no              |
| `meeting-notes`        | Meeting notes, lighter than minutes: date, time, place, attendees, purpose box; unnumbered headings         | no              |
| `quotation`            | Price quotation: seller, number, validity; prepared for and by, delivery and payment terms                  | no              |
| `purchase-order`       | Purchase order: buyer, number, delivery date; supplier and ship to address, payment terms                   | no              |
| `delivery-note`        | Delivery note: shipper, number, customer order; deliver to address and shipment details                     | no              |
| `credit-note`          | Credit note: seller, number, original invoice; credit to customer and refund details                        | no              |
| `receipt`              | Payment receipt: seller, number, paid invoice; received from payer and payment details                      | no              |
| `statement`            | Statement of account: period, customer account; statement for and balance summary                           | no              |
| `payment-reminder`     | Payment reminder: overdue invoice and due date; customer, amount due and pay by date                        | no              |
| `timesheet`            | Timesheet: number, period and project; client, consultant, total hours, rate and approver                   | no              |
| `expense-report`       | Expense report: number, period and project; employee, total, advance, due to employee and approver          | no              |
| `hello-world`          | Title banner with subtitle, author, date and version line                                                   | no              |
| `contract`             | Contract: parties with representatives, clauses numbered by headings, no page breaks; initials footer       | no              |
| `nda`                  | Non-disclosure agreement: contract in navy, with purpose, effective date and confidentiality period         | no              |
| `sla`                  | Service level agreement: contract in teal, with service, effective date, term, availability and support hours | no              |

Tables of contents are filled when Word updates fields, e.g. by `update-fields.ps1`.

`letter` uses its own variables, all optional: `company.address`, `company.phone`, `company.email`,
`company.website` and `company.registration` for letterhead and first page footer, `recipient.name`,
`recipient.company`, `recipient.address` and `recipient.city` for the address block, one line each, and `letter.place`
before the date. `document.title` is the bold subject line. The salutation, body, closing and signature are written in
`document.md`, since generated content follows the template content.

`invoice` shares `company.*` and `recipient.*` variables with `letter` and adds `company.vat`, `company.bank`,
`company.iban`, `company.swift`, `recipient.vat`, `invoice.number`, `invoice.due`, `invoice.reference` and
`invoice.terms`; `document.date` is the invoice date. Line items, totals and notes are written in `document.md`, e.g.
Markdown tables with right aligned amount columns (`|---:|`); the generator does not compute amounts.

`quotation` has the same layout and variables as `invoice`, except `quote.number`, `quote.valid` (valid until date),
`quote.reference`, `quote.delivery` and `quote.terms` (payment terms) instead of invoice and bank variables;
`document.author` is shown as preparer and `document.subtitle`, if set, as subject line above the content.

`purchase-order` has the same layout too, with the company as buyer and `recipient.*` variables as supplier. It adds
`order.number`, `order.delivery` (deliver by date), `order.reference`, `order.terms` (payment terms) and
`shipping.name`, `shipping.address` and `shipping.city` for the ship to block; `document.subtitle`, if set, is the
subject line. An authorization or signature line belongs in `document.md`, after the items.

`delivery-note` has the same layout, with the company as shipper and `recipient.*` variables as deliver to address. It
adds `delivery.number`, `delivery.order` (customer order), `delivery.reference`, `delivery.carrier`,
`delivery.tracking`, `delivery.packages` and `delivery.weight`; `document.subtitle`, if set, is the subject line.
Items, usually without prices, e.g. ordered, delivered and backorder quantities, and a received by line belong in
`document.md`.

`credit-note` has the same layout, with `recipient.*` variables as the credited customer. It adds `credit.number`,
`credit.invoice` (original invoice), `credit.reference`, `credit.method` (refund method), `recipient.iban` and
`credit.reason`; `document.subtitle`, if set, is the subject line. Credited items and totals, e.g. negative amounts,
belong in `document.md`.

`proforma-invoice` is `invoice` with `proforma.number`, `proforma.valid` (valid until date), `proforma.reference` and
`proforma.terms` instead of invoice variables, the same bank details, `document.subtitle`, if set, as subject line and
a fixed "This proforma invoice is not a tax invoice." notice.

`receipt` has the same layout, with `recipient.*` variables as payer. It adds `receipt.number`, `receipt.invoice` (paid
invoice), `receipt.reference`, `receipt.amount`, shown in bold, `receipt.method`, `receipt.transaction` and
`receipt.paid` (payment date); `document.subtitle`, if set, is the subject line, under a fixed "Payment received with
thanks." notice. Paid items, if any, belong in `document.md`.

`statement` is a statement of account with the same layout, with `recipient.*` variables as customer. It adds
`statement.number`, `statement.period`, `statement.account` (customer account), `statement.opening`,
`statement.invoiced`, `statement.paid` and `statement.balance`, shown in bold; `document.subtitle`, if set, is the
subject line. Transactions, e.g. date, document, description, debit, credit and running balance columns, belong in
`document.md`.

`payment-reminder` has the same layout, with `recipient.*` variables as customer and `company.iban` for payment. It
adds `reminder.number`, `reminder.invoice` (overdue invoice), `reminder.due` (its due date), `reminder.amount`, shown
in bold, `reminder.overdue`, e.g. `10 days`, and `reminder.deadline` (pay by date); `document.subtitle`, if set, is the
subject line, under a fixed "If you have already paid, please disregard this reminder." notice. The overdue invoices
table and the reminder text belong in `document.md`.

`timesheet` has the same layout, with `recipient.*` variables as client. It adds `timesheet.number`,
`timesheet.period`, `timesheet.project`, `timesheet.reference` (client purchase order), `timesheet.consultant`,
`timesheet.hours`, shown in bold, `timesheet.rate` and `timesheet.approver`; `document.subtitle`, if set, is the
subject line. Time entries, e.g. date, task and hours columns, and approval signatures belong in `document.md`.

`expense-report` has the same layout, with the company as employer and an employee block instead of `recipient.*`
variables: `expense.employee`, `expense.department`, `expense.id` (employee number) and `expense.iban` for
reimbursement. It adds `expense.number`, `expense.period`, `expense.project`, `expense.center` (cost center),
`expense.total`, `expense.advance`, `expense.due` (due to employee), shown in bold, and `expense.approver`;
`document.subtitle`, if set, is the subject line. Expense lines, e.g. date, category, description, receipt and amount
columns, and approval signatures belong in `document.md`.

`contract` has its own layout: centered title, `document.subtitle`, and a line with `contract.number`, `contract.place`
and `document.date`, then the parties, one under the other. The first party is the company, with `company.address`,
`company.registration`, `company.vat`, `company.representative` and `company.role`; the second one is the customer,
with `recipient.company`, `recipient.address`, `recipient.city`, `recipient.registration`, `recipient.vat`,
`recipient.name`, as representative, and `recipient.role`. `contract.party1` and `contract.party2` are the names the
parties are referred to by, e.g. `Provider` and `Client`. Clauses are `#` headings in `document.md`, numbered 1, 1.1
and so on, that follow each other without page breaks. Every page has an initials line in its footer; pages after the
first have the title, number and page X of Y in their header. Signatures belong at the end of `document.md`, since
nothing can follow generated content, e.g. as a two column table with the party names, signature and date lines.

`manual`, a user manual, has a cover page with `company.name`, `document.title` as product name, `document.version`,
`document.subtitle`, `document.author` and `document.date`, and a table of contents on the second page, filled when
Word updates fields. Chapters, `#` headings, start on a new page; the page header repeats product, version and the
current chapter title, from a `STYLEREF` field, and block quotes are note boxes, e.g. `> **Note:** ...`.

`specification`, a technical specification, has a cover page with `company.name`, `document.title`, `document.subtitle`
and a document control table: `spec.id`, `document.version`, `spec.status`, e.g. `Draft` or `Approved`,
`document.author`, `document.date`, `spec.approver` and `spec.classification`; a row keeps its label, with an empty
value, when its property is not set. Second page has revisions, from `revisions.md`, and table of contents. Chapters
start on a new page; the page header shows document ID, title and classification, the footer version and status.

`requirements`, a business requirements document, is lighter than `specification` and flows without page breaks. It
shows `document.title` as project name, `document.subtitle` and details: `req.owner`, `req.sponsor`, `req.status`,
`document.version` and `document.date`, each line left out, label included, when its value is not set. MoSCoW tiles
beside the details count requirements from `req.must`, `req.should`, `req.could` and `req.wont`. Purpose and
requirements tables, with ID, priority and acceptance criterion, are `#` headings in `document.md`, numbered.

`business-plan` has a cover page with `company.name`, `document.title`, `document.subtitle`, `plan.period`, e.g.
`2027 to 2029`, key figure tiles for `plan.funding` (funding sought), `plan.revenue` (revenue target) and
`plan.breakeven`, a prepared by block with `document.author`, `document.date`, `company.address`, `company.email`,
`company.phone` and `company.website`, each contact line left out when its value is not set, and a
`plan.confidentiality` notice. Second page has the table of contents. Chapters start on a new page; the page header
shows company and plan period, the footer the title and page X of Y.

`proposal`, a project proposal, has a cover page with `document.title`, `document.subtitle`, prepared for the customer,
`recipient.name`, `recipient.company`, `recipient.address` and `recipient.city`, prepared by `document.author` of
`company.name`, with `company.email` and `company.phone`, and the `proposal.number`, `document.date` and
`proposal.valid` (valid until) lines, each left out, label included, when its value is not set. Sections, e.g.
executive summary, scope, timeline and budget tables, are `#` headings in `document.md`, numbered and without page
breaks; pages after the cover have a running header and a page X of Y footer.

`business-case`, an investment case before the charter, shows `case.number` on the right of the label line,
`document.title` as investment, `document.subtitle` and a case facts table: `case.sponsor`, `document.date`,
`document.author` (prepared by), `case.status`, `case.board` (decided by) and `case.due` (decide by); a fact keeps its
label, with an empty value, when its property is not set. A recommendation box shows `case.recommendation`, and
investment tiles `case.cost`, `case.benefit` (benefit a year), `case.payback` and `case.npv` (net present value), for
the recommended option. Summary, problem, options, costs and benefits, risks and decision are `#` headings in
`document.md`, numbered and without page breaks.

`statement-of-work`, work agreed under a master agreement, shows `sow.number` on the right of the label line,
`document.title` as engagement, `document.subtitle` and a facts table: `sow.client`, `document.date`, `sow.supplier`,
`sow.agreement` (master agreement), `sow.contact` (client contact) and `document.author` (supplier contact); a fact
keeps its label, with an empty value, when its property is not set. Engagement tiles show `sow.start`, `sow.end`,
`sow.price` and `sow.pricing`, e.g. `Fixed price`. Background, scope, deliverables, price and payment, assumptions,
acceptance and signatures are `#` headings in `document.md`, numbered and without page breaks.

`status-report`, a project status report, shows `document.title` as project name, `document.subtitle`, e.g.
`Weekly status`, and a details block: `status.number`, `status.period`, `document.date`, `document.author` and
`status.sponsor`, each line left out, label included, when its value is not set. Status at a glance tiles show
`status.overall`, `status.schedule`, `status.budget` and `status.scope`, e.g. `On track` or `At risk`. Highlights,
milestones and risks tables and next steps are `#` headings in `document.md`, numbered and without page breaks.

`status-update`, a short weekly update of a team or a person, is lighter than `status-report`: a status update label
with `update.period` on the right, `document.title` as team or work stream and `document.subtitle`, then
`document.author` as sender, `update.audience` and `update.status`, in bold accent color, each line left out, label
included, when its value is not set, and an in short box with `update.summary`. Its heading styles are unnumbered, so
done, next, blockers and help needed are `#` headings without numbers. The footer shows `company.name`,
`document.title` and `update.period`.

`executive-status`, an executive status report for sponsors and boards, puts the message first: `executive.period` on
the right of the label line, `document.title` as project name and `document.subtitle`, then details `executive.sponsor`,
`executive.manager` and `document.date`, each line left out when its value is not set, beside an overall status box with
`executive.overall` and `executive.trend`, the trend line left out when not set. A summary box, shaded with a thick left
bar, shows `executive.summary`; its label is kept when the summary is not set. Tiles show `executive.complete`,
`executive.spent`, `executive.forecast` and `executive.golive`. Status by area, decisions needed and top risks are `#`
headings in `document.md`.

`dashboard`, a one page project status dashboard, uses A4 landscape pages and shows `document.title`,
`document.subtitle` and a details line, `dash.period`, `dash.manager` and `document.date`, on a dark header band; each
detail is left out when its value is not set. Status tiles show `dash.overall`, `dash.schedule`, `dash.budget` and
`dash.scope`, and figure tiles `dash.progress`, `dash.spent`, `dash.risks` and `dash.issues`; tiles keep their label
when not set. Values are plain text, e.g. `At risk` or `62%`; tile colors do not change with them. Highlights and
milestones are `#` headings in `document.md`, numbered and without page breaks.

`charter`, a project charter, shows `document.title` as project name, `document.subtitle` and a project facts table:
`charter.sponsor`, `charter.manager`, `charter.start`, `charter.end`, `charter.budget`, `charter.status`, e.g.
`Approved`, `document.version` and `document.date`; a fact keeps its label, with an empty value, when its property is
not set. Purpose, objectives, scope, milestones, stakeholders and approval are `#` headings in `document.md`, numbered
and without page breaks; `<br>` line breaks in approval table cells leave room for signatures.

`project-plan`, a project management plan, follows the approved charter. Its first page shows `company.name`, a
project management plan label, `document.title` as project name, `document.subtitle` and a plan facts table:
`pmp.sponsor`, `pmp.manager`, `document.version`, `pmp.status`, e.g. `Approved`, `pmp.start`, `pmp.finish`,
`pmp.budget` and `pmp.approver`; a fact keeps its label, with an empty value, when its property is not set. A table of
contents follows; update fields in Word to fill it. Introduction, scope, schedule, budget, organization, risk
management, quality, communication, change control and approval are `#` headings in `document.md`, from the second
page, numbered and without page breaks. From the second page, the header shows the title and the footer
`document.version`, `pmp.status` and page X of Y.

`kickoff`, a project kickoff, shows `document.title` as project name and `document.subtitle` on a banner in accent
color, then details: `document.date` with `kickoff.time`, `kickoff.location`, `kickoff.sponsor` and
`kickoff.manager`, each line left out, label included, when its value is not set. Project at a glance tiles show
`kickoff.start`, `kickoff.finish`, `kickoff.budget` and `kickoff.team`. Goals, scope, team, plan and next steps are `#`
headings in `document.md`, numbered and without page breaks.

`schedule`, a project schedule, uses A4 landscape pages and shows `document.title` as project name,
`document.subtitle` and details: `schedule.manager`, `schedule.baseline`, `document.version` and `document.date` as
status date, each line left out, label included, when its value is not set. Summary tiles show `schedule.start`,
`schedule.finish`, `schedule.progress` and `schedule.milestone` (next milestone). Tasks, milestones and timeline tables
are `#` headings in `document.md`, numbered and without page breaks; timeline bars can be drawn with block characters,
e.g. `` `░░████░░` ``, which have the same width, so bars line up.

`wbs`, a work breakdown structure, has the same layout as `risk-register` and shows details `wbs.owner`,
`document.version`, `document.date` and `wbs.baseline`, each line left out, label included, when its value is not
set. Summary tiles show `wbs.packages` (work packages), `wbs.effort`, `wbs.budget` and `wbs.deliverables`, added up by
hand from the WBS. The WBS table, with codes such as 1 and 1.1 and summary rows in bold, and the WBS dictionary are `#`
headings in `document.md`, numbered and without page breaks.

`roadmap`, a project or product roadmap, uses A4 landscape pages and shows `document.title`, `document.subtitle` and a
details line: `roadmap.owner`, `document.version`, `document.date` and `roadmap.horizon`, each part left out when its
value is not set. Three blocks, from dark to light accent color, show the periods of the now, next and later horizons
from `roadmap.now`, `roadmap.next` and `roadmap.later`. Themes and milestones are `#` headings in `document.md`,
numbered and without page breaks; for dated tasks and a timeline, use `schedule`.

`risk-register` uses A4 landscape pages and shows `document.title` as project name, `document.subtitle` and details:
`risk.owner`, `document.version`, `document.date` and `risk.review` (next review), each line left out, label included,
when its value is not set. Summary tiles show `risk.total`, `risk.high`, `risk.medium` and `risk.low`, counted by hand
from the register. Open and closed risks tables are `#` headings in `document.md`, numbered and without page breaks.

`risk-assessment`, a risk assessment before a phase, decision or contract, shows `document.title` and
`document.subtitle`, then a facts table with `assessment.owner`, `document.version`, `assessment.scope`,
`document.date`, `assessment.appetite` and `assessment.review`. Tiles show `assessment.assessed`, `assessment.above`
(above appetite), `assessment.highest` (highest score) and `assessment.new` (new risks). A scoring matrix of probability
by impact, from 1 to 5 each, is part of the template: every cell shows its score and is shaded by band, low 1 to 4,
medium 5 to 9, high 10 to 14 and very high 15 to 25, with a band legend below. Scope and method, assessed risks and
conclusions are `#` headings in `document.md`.

`risk-response`, a risk response plan, shows `document.title` and `document.subtitle`, then details `response.owner`,
`response.approver`, `document.version`, `document.date`, `response.review` (next review) and `response.contingency`, in
bold accent color, each line left out, label included, when its value is not set. Tiles count the risks answered by each
strategy: `response.avoid`, `response.mitigate`, `response.transfer` and `response.accept`, each bar in its own color.
Responses, triggers and contingency and residual risk are `#` headings in `document.md`; where `risk-register` lists
every risk, the response plan details the actions for the risks that need them, with the same risk IDs.

`risk-summary`, a risk register summary for a steering group, has the same layout as `change-summary` and shares
`risk.owner`, `risk.total` and `risk.high` with `risk-register`: `risk.period` on the right of the label line, then
details `risk.owner`, `risk.log` (risk register version) and `document.date`. This period tiles show `risk.raised`,
`risk.closed`, `risk.total` (open now) and `risk.high`; exposure tiles show `risk.trend`, e.g. `Stable`,
`risk.overdue` (responses overdue), `risk.issues` (became issues) and `risk.contingency` (contingency left). Top risks,
closed risks and outlook are `#` headings in `document.md`.

`stakeholder-register` has the same layout as `risk-register` and shows details `stakeholder.owner`, `document.version`,
`document.date` and `stakeholder.review` (next review), each line left out when its value is not set. Power and
interest grid tiles count stakeholders to manage closely, keep satisfied, keep informed and monitor, from
`stakeholder.manage`, `stakeholder.satisfy`, `stakeholder.inform` and `stakeholder.monitor`. Stakeholders and
engagement plan tables are `#` headings in `document.md`, numbered and without page breaks.

`engagement-plan`, a stakeholder engagement plan, follows the stakeholder register: `document.title` and
`document.subtitle`, then a facts table with `engagement.owner`, `document.version`, `engagement.approver`,
`document.date`, `engagement.register` and `engagement.review`. Tiles show `engagement.stakeholders`,
`engagement.target` (on target), `engagement.gaps` (gaps to close) and `engagement.resistant`. A legend of the five
engagement levels, unaware, resistant, neutral, supportive and leading, is part of the template and explains the C
(current) and D (desired) marks of the engagement matrix. Engagement matrix and actions to close gaps are `#` headings
in `document.md`.

`issue-log` has the same layout as `risk-register` and shows details `issue.owner`, `document.version`, `document.date`
and `issue.review` (next review), each line left out when its value is not set. Summary tiles count open, high
priority, overdue and closed issues from `issue.open`, `issue.high`, `issue.overdue` and `issue.closed`. Open and
closed issues tables are `#` headings in `document.md`, numbered and without page breaks.

`issue-summary`, an issue log summary for steering meetings, reports how issues move without the full log:
`summary.period` on the right of the label line, `document.title` and `document.subtitle`, then details `summary.owner`,
`summary.log` (issue log version) and `document.date`, each line left out when its value is not set. Flow tiles show
`summary.opened`, `summary.closed`, `summary.net` (net change) and `summary.open` (open now); an age strip shows open
issues `summary.week` (under 1 week), `summary.month` (1 to 4 weeks), `summary.quarter` (1 to 3 months) and
`summary.older` (over 3 months), bars darker as issues get older. Issues needing attention, open issues by priority and
closed issues are `#` headings in `document.md`.

`escalation`, an issue escalation, is laid out like `resource-request`: `escalation.number` on the right of the label
line, `document.title` as the issue and `document.subtitle`, then a facts table with `escalation.project`,
`escalation.raiser`, `escalation.to`, `document.date`, `escalation.severity` and `escalation.due` (decide by). A
decision needed box, shaded with a thick left bar, shows `escalation.ask`, the one question to decide; its label is kept
when the question is not set. Tiles show `escalation.issue`, e.g. the issue log ID, `escalation.since` (open since),
`escalation.schedule` and `escalation.cost` impact. Issue, options, recommendation and decision are `#` headings in
`document.md`.

`change-summary`, a change summary for the change board or steering group, reports changes without the full log and
shares `changes.*` names with `change-log`: `changes.period` on the right of the label line, `document.title` and
`document.subtitle`, then details `changes.owner`, `changes.board`, `changes.log` (change log version) and
`document.date`, each line left out when its value is not set. This period tiles show `changes.raised`,
`changes.approved`, `changes.rejected` and `changes.pending`; approved to date tiles show `changes.cost`,
`changes.schedule`, `changes.used` (contingency used) and `changes.left` (contingency left). Decisions needed, approved
changes and outlook are `#` headings in `document.md`.

`decision-summary`, a decision summary for steering meetings, has the same layout as `change-summary` and shares
`decisions.*` names with `decision-log`: `decisions.period` on the right of the label line, then details
`decisions.owner`, `decisions.body` (decided by), `decisions.log` (decision log version) and `document.date`. This
period tiles show `decisions.decided`, `decisions.pending`, `decisions.overdue` and `decisions.revisited`; decision
speed tiles show `decisions.days` (average days to decide), `decisions.oldest` (oldest pending), `decisions.ontime`
(decided on time) and `decisions.escalated`. Decisions needed, decisions taken and outlook are `#` headings in
`document.md`.

`lessons-summary`, a lessons learned summary for a steering group or project office, has the same layout as
`change-summary` and shares `lessons.*` names with `lessons-register`: `lessons.period` on the right of the label line,
then details `lessons.owner`, `lessons.log` (lessons register version) and `document.date`. This period tiles show
`lessons.logged`, `lessons.applied`, `lessons.open` and `lessons.shared`; value of lessons tiles show `lessons.reused`
(reused elsewhere), `lessons.repeats` (repeat problems), `lessons.cost` (cost avoided) and `lessons.time` (time saved).
Top lessons, open lessons and outlook are `#` headings in `document.md`.

`assumptions-summary`, an assumptions log summary for steering meetings, has the same layout as `change-summary` and
shares `assumptions.*` names with `assumptions-log`: `assumptions.period` on the right of the label line, then details
`assumptions.owner`, `assumptions.log` (assumptions log version) and `document.date`. This period tiles show
`assumptions.logged`, `assumptions.validated`, `assumptions.open` and `assumptions.invalid`; validation tiles show
`assumptions.due` (due in 30 days), `assumptions.overdue`, `assumptions.high` (high impact open) and
`assumptions.became` (now risk or issue). Assumptions to watch, closed assumptions and outlook are `#` headings in
`document.md`.

`dependency-summary`, a dependency log summary for steering meetings, has the same layout as `change-summary` and shares
`dependencies.*` names with `dependency-log`: `dependencies.period` on the right of the label line, then details
`dependencies.owner`, `dependencies.log` (dependency log version) and `document.date`. Status tiles show
`dependencies.tracked`, `dependencies.met`, `dependencies.risk` (at risk) and `dependencies.late`; direction and timing
tiles show `dependencies.incoming`, `dependencies.outgoing`, `dependencies.due` (due in 30 days) and
`dependencies.ontime` (met on time). Dependencies to watch, met dependencies and outlook are `#` headings in
`document.md`.

`benefits-summary`, a benefits register summary for a sponsor or steering group, has the same layout as `change-summary`
and shares `benefits.*` names with `benefits-register`: `benefits.period` on the right of the label line, then details
`benefits.owner`, `benefits.log` (benefits register version) and `document.date`. Tiles at period end show
`benefits.count`, `benefits.expected`, `benefits.realized` and `benefits.risk`; realization tiles show `benefits.share`
(share realized), `benefits.measured`, `benefits.ontrack` and `benefits.review` (next review). Benefits to watch,
realized value and outlook are `#` headings in `document.md`.

`action-summary`, an action log summary for a steering group or team meeting, has the same layout as `change-summary`
and shares `actions.owner`, `actions.open`, `actions.overdue` and `actions.due` with `action-log`: `actions.period` on
the right of the label line, then details `actions.owner`, `actions.log` (action log version) and `document.date`. This
period tiles show `actions.raised`, `actions.closed`, `actions.open` (open now) and `actions.overdue`; follow-through
tiles show `actions.ontime` (done on time), `actions.due` (due this week), `actions.oldest` (oldest open) and
`actions.days` (days to close). Actions needing attention, actions closed and outlook are `#` headings in `document.md`.

`change-log`, a project change log on landscape pages, has the same layout as `issue-log`: details `changes.owner`,
`changes.board` (change board), `document.version`, `document.date` and `changes.review` (next review), each line left
out when its value is not set, beside tiles for `changes.raised`, `changes.approved`, `changes.rejected` and
`changes.pending`. Pending and decided changes are `#` headings with tables in `document.md`; where `change-request`
details one change, the change log keeps the history of all of them.

`decision-log`, a project decision log on landscape pages, has the same layout too: details `decisions.owner`,
`decisions.body` (who decides), `document.version`, `document.date` and `decisions.review` (next review), each line left
out when its value is not set, beside tiles for `decisions.decided`, `decisions.pending`, `decisions.overdue` and
`decisions.revisited`. Pending decisions and decisions taken are `#` headings with tables in `document.md`; a rationale
and the options not chosen keep decisions from being reopened.

`lessons-register`, a project lessons register on landscape pages, has the same layout: details `lessons.owner`,
`document.version`, `document.date` and `lessons.review` (next review), each line left out when its value is not set,
beside tiles for `lessons.logged`, `lessons.applied`, `lessons.open` and `lessons.shared`. Open and applied lessons are
`#` headings with tables in `document.md`. The register is kept from the start, so that the project itself acts on its
lessons; `lessons-learned` is the review at the end.

`assumptions-log`, a project assumptions log on landscape pages, has the same layout: details `assumptions.owner`,
`document.version`, `document.date` and `assumptions.review` (next review), each line left out when its value is not
set, beside tiles for `assumptions.logged`, `assumptions.validated`, `assumptions.open` and `assumptions.invalid`. Open
and closed assumptions are `#` headings with tables in `document.md`, with the impact if an assumption is wrong and how
it is validated.

`dependency-log`, a project dependency log on landscape pages, has the same layout: details `dependencies.owner`,
`document.version`, `document.date` and `dependencies.review` (next review), each line left out when its value is not
set, beside tiles for `dependencies.tracked`, `dependencies.met`, `dependencies.risk` (at risk) and `dependencies.late`.
Open and met dependencies are `#` headings with tables in `document.md`; direction tells deliveries the project waits
for, in, from deliveries others wait for, out.

`benefits-register`, a project benefits register on landscape pages, has the same layout: details `benefits.owner`,
usually the sponsor, `document.version`, `document.date` and `benefits.review` (next review), each line left out when
its value is not set, beside tiles for `benefits.count`, `benefits.expected` and `benefits.realized`, both a year, e.g.
`EUR 310,000`, and `benefits.risk` (at risk). Benefits and their value are `#` headings with tables in `document.md`,
with measure, baseline, target and actual; benefits are often realized after closure, so the register outlives the
project.

`action-log`, a project action log on landscape pages, has the same layout: details `actions.owner`, `document.version`,
`document.date` and `actions.review` (next review), each line left out when its value is not set, beside tiles for
`actions.open`, `actions.due` (due this week), `actions.overdue` and `actions.done`. Open and done actions are `#`
headings with tables in `document.md`, each action with the meeting or review it comes from; where `minutes` record one
meeting, the action log follows actions across meetings.

`raci`, a RACI matrix on landscape pages, shows `document.title` and `document.subtitle`, then details `raci.owner`,
`raci.approver`, `document.version`, `document.date` and `raci.review`, each line left out when its value is not set,
beside a legend of the four RACI letters: R responsible, does the work; A accountable, owns the result, exactly one per
activity; C consulted, asked before; I informed, told after. The legend is part of the template. Responsibilities, a
table of activities by roles with RACI letters in its cells, and roles are `#` headings in `document.md`.

`communication-plan` shows `document.title` as project name, `document.subtitle` and a plan facts table: `comms.owner`,
`document.version`, `comms.approver`, `document.date`, `comms.distribution` and `comms.review` (next review); a cell
keeps its label, with an empty value, when its property is not set. Objectives, audiences, communication matrix and
escalation are `#` headings in `document.md`, numbered and without page breaks.

`budget`, a project budget, shows `document.title` as project name, `document.subtitle` and details: `budget.owner`,
`budget.sponsor`, `budget.period`, `budget.currency`, `document.version` and `document.date`, each line left out,
label included, when its value is not set. Summary tiles show `budget.total` (approved budget), `budget.actual` (actual
cost to date), `budget.forecast` (forecast at completion) and `budget.variance`, as formatted amounts, e.g.
`EUR 248,000`. Cost breakdown and spending tables are `#` headings in `document.md`, numbered and without page breaks;
right aligned columns line up amounts.

`resource-plan`, a project resource plan, shows a title block with a thick accent bar on the left: `document.title`,
`document.subtitle` and details `resource.owner`, `resource.period`, `document.version` and `document.date`, each line
left out, label included, when its value is not set. Resource tiles show `resource.people`, `resource.fte` (peak FTE),
`resource.internal` and `resource.external` effort, e.g. `420 days`. Roles, allocation by month and gaps are `#`
headings in `document.md`, numbered and without page breaks; right aligned columns line up percentages.

`resource-request`, a resource request, is laid out like `change-request`: `request.number` on the right of the label
line, `document.title` as the role asked for and `document.subtitle`, then a facts table with `request.project`,
`request.requester`, `request.manager` (resource manager), `document.date`, `request.priority` and `request.status`; a
fact keeps its label when its value is not set. Tiles show `request.people`, `request.allocation`, `request.start` and
`request.end`. Role, reason, what happens if the request is not filled and the decision are `#` headings in
`document.md`; where `resource-plan` plans the whole team, a resource request asks for specific people.

`procurement-plan`, a project procurement plan, shows `document.title` and `document.subtitle`, then details beside
tiles: `procure.owner`, `procure.approver`, `procure.policy`, `document.version`, `document.date` and `procure.review`
(next review), each line left out, label included, when its value is not set. Tiles show `procure.packages`,
`procure.value` (estimated), `procure.contracted` and `procure.open` (open tenders). Packages, make or buy, selection
criteria and contract management are `#` headings in `document.md`, numbered and without page breaks.

`quality-plan`, a project quality plan, shows `document.title` as project name, `document.subtitle` and a plan facts
table: `quality.owner`, `document.version`, `quality.approver`, `document.date`, `quality.standards` and
`quality.review` (next review); a cell keeps its label, with an empty value, when its property is not set. Quality
target tiles show `quality.tests` (test pass rate), `quality.defects` (open defects at release), `quality.availability`
and `quality.satisfaction`. Objectives, acceptance criteria, reviews and defect management are `#` headings in
`document.md`, numbered and without page breaks.

`test-plan`, a project test plan, shows `document.title` and `document.subtitle`, then details `test.owner`,
`test.release` (release under test), `test.environment`, `document.version` and `document.date`, each line left out,
label included, when its value is not set. Tiles, with a thick left bar, show `test.cases`, `test.cycles`, `test.start`
and `test.finish`. Scope, test levels, entry and exit criteria, schedule and defects are `#` headings in `document.md`,
numbered and without page breaks; where `quality-plan` sets quality targets for the project, a test plan says how one
release is tested.

`test-report`, a project test report, has the same layout as `test-plan` and shares its `test.owner`, `test.release`,
`test.start` and `test.finish` names: details show the release, the test period, `document.version`, `document.date` and
`test.recommendation`, in bold accent color, each line left out when its value is not set; the period line needs both
dates. Tiles show `test.passed`, `test.failed`, `test.blocked` and `test.defects` (open defects). Results, defects and
sign-off are `#` headings in `document.md`.

`change-request` shows `document.title` as change title, `document.subtitle` and a request facts table:
`change.number`, `document.date`, `change.project`, `change.priority`, `change.requester` and `change.status`; a fact
keeps its label, with an empty value, when its property is not set. Impact tiles show `change.schedule`,
`change.cost`, `change.scope` and `change.risk`, e.g. `+2 weeks` or `EUR 18,000`. Description, reason, impact,
alternatives and decision are `#` headings in `document.md`, numbered and without page breaks.

`phase-gate`, a review at the end of a project phase, shows `gate.gate`, e.g. `Gate 2`, on the right of the label line,
`document.title` as project name, `document.subtitle` and a gate facts table: `gate.phase` (phase done),
`document.date`, `gate.next` (next phase), `gate.board` (gatekeeper), `gate.manager` and `gate.review` (next gate); a
fact keeps its label, with an empty value, when its property is not set. A gate decision box shows `gate.decision`,
e.g. `Go`, `Go with conditions`, `Hold` or `Stop`, and readiness tiles `gate.criteria` (criteria met),
`gate.schedule`, `gate.budget` and `gate.risks` (high risks). Phase summary, gate criteria, conditions, next phase and
approval are `#` headings in `document.md`, numbered and without page breaks.

`lessons-learned`, a post-project review, shows `document.title` as project name, `document.subtitle` and details:
`lessons.period`, `document.date` as review date, `lessons.facilitator`, `lessons.participants` and `document.author`,
each line left out, label included, when its value is not set. Project outcome tiles show `lessons.schedule`,
`lessons.budget`, `lessons.scope` and `lessons.quality`, e.g. `On time` or `3% over`. What went well, what to improve
and recommendations are `#` headings in `document.md`, numbered and without page breaks.

`lessons-workshop`, a lessons learned workshop, plans the session that produces the lessons: `document.title` and
`document.subtitle`, then details `document.date`, `workshop.time`, `workshop.location`, `workshop.facilitator` and
`workshop.participants`, each line left out when its value is not set, beside a goal box with `workshop.goal`, its label
kept when the goal is not set. Tiles show `workshop.duration`, `workshop.people` (participants), `workshop.topics` and
`workshop.output`. Agenda, ground rules, topics and follow-up are `#` headings in `document.md`; the workshop's lessons
then go to `lessons-learned` or `lessons-register`.

`retrospective`, a sprint or iteration retrospective, shows `document.title` as team or project, `document.subtitle`
as sprint, and details: `retro.period`, `retro.facilitator` and `retro.participants`, each line left out, label
included, when its value is not set. A sprint goal box shows `retro.goal` and delivery tiles show `retro.committed`,
`retro.completed`, `retro.velocity` and `retro.mood`; box and tiles keep their label when not set. Review, what went
well, what to improve and actions are `#` headings in `document.md`, numbered and without page breaks. For a review at
the end of a whole project, use `lessons-learned`.

`closure-report`, a project closure report, shows `document.title` as project name, `document.subtitle`, a closure
facts table with `closure.sponsor`, `document.date` as closure date, `closure.manager` and `closure.acceptance`, and a
planned versus actual table: `closure.finish.planned`, `closure.finish.actual`, `closure.budget.planned`,
`closure.budget.actual`, `closure.scope.planned` and `closure.scope.actual`. A fact or table cell stays empty, label
kept, when its property is not set. Summary, objectives, handover, open items and sign-off are `#` headings in
`document.md`, numbered and without page breaks.

`handover`, a project handover, shows `document.title` as project name, `document.subtitle` and two boxes with an
arrow between them: `handover.from`, the party handing over, and `handover.to`, the party receiving, each keeping its
label when not set. Details show `handover.date`, `handover.service`, `document.version` and `handover.warranty`
(warranty end), each line left out, label included, when its value is not set. Deliverables, open items, support and
sign-off are `#` headings in `document.md`, numbered and without page breaks.

`release-notes` shows `document.title` as product name, `document.version` under it, `document.subtitle`, e.g.
`Feature release`, and a details block: `document.date` as release date, `release.build`, `release.previous` (previous
version) and `release.support` (supported until), each line left out, label included, when its value is not set. New
features, improvements, fixed issues table, known issues and upgrade notes are `#` headings in `document.md`, numbered
and without page breaks.

`incident-report`, a post-incident review, shows `incident.number` on the right of the label line, `document.title`
as incident, `document.subtitle` and a facts table: `incident.service`, `document.date`, `incident.severity`,
`incident.status`, `document.author` (reported by) and `incident.lead`; a fact keeps its label, with an empty value,
when its property is not set. An impact box shows `incident.impact`, and tiles `incident.duration`, `incident.users`
(users affected), `incident.detect` (time to detect) and `incident.actions` (open actions). Summary, timeline, root
cause, resolution, actions and lessons are `#` headings in `document.md`, numbered and without page breaks.

`agenda`, a meeting agenda, shows `document.title` as meeting name, `document.subtitle`, and a date block with
`document.date` and `meeting.time` beside details: `meeting.location`, `meeting.join` (video call link),
`meeting.chair`, `meeting.attendees` and `meeting.papers` (papers due), each line left out, label included, when its
value is not set. Agenda items, preparation and papers are `#` headings in `document.md`, numbered and without page
breaks; agenda items are a table with time, item, lead and purpose.

`minutes`, meeting minutes, shows `document.title` as meeting name, `document.subtitle`, e.g. `Meeting 12`, and a
details block: `document.date` with `meeting.time`, `meeting.location`, `meeting.chair`, `document.author` as minutes
taker, `meeting.attendees`, `meeting.absent` and `meeting.next`, in bold. Every detail line, label included, is left
out when its value is not set. Agenda items are `#` headings in `document.md`, numbered and without page breaks;
decisions and an action items table, e.g. action, owner and due date columns, belong there too.

`meeting-notes`, notes of a working session, workshop or call, is lighter than `minutes`: a meeting notes label
with `document.date` on the right, `document.title` as meeting name and `document.subtitle`, then `notes.time`,
`notes.location`, `notes.attendees` and `document.author` as note taker, each line left out, label included, when its
value is not set, and a purpose box with `notes.purpose`. Its heading styles are unnumbered, so notes, decisions,
actions and next steps are `#` headings without numbers; an actions table, e.g. action, owner and due date columns,
belongs there. The footer shows `document.title` and `document.date`.

`nda`, a non-disclosure agreement, has the `contract` layout and variables, in navy. It adds, under the parties,
`nda.purpose`, `nda.effective` (effective date) and `nda.term` (confidentiality period), each on its own line, with
its label, and has "Confidential" in every page footer. Definitions, obligations and other clauses belong in
`document.md`.

`sla`, a service level agreement, has the `contract` layout and variables, in teal. It adds, under the parties,
`sla.service`, `sla.effective` (effective date), `sla.term`, `sla.availability` (availability target) and `sla.hours`
(support hours), each on its own line, with its label. Service levels, service credits, reporting and other clauses
belong in `document.md`, as tables where they are measures.

`policy`, a company policy, e.g. travel, security or remote work, shows `policy.number` on the right of the label
line, `document.title` as policy name, `document.subtitle` and a facts table: `policy.owner`, `document.version`,
`policy.approver`, `policy.effective` (effective date), `policy.scope` (applies to) and `policy.review` (next review); a
fact keeps its label, with an empty value, when its property is not set. A policy statement box shows
`policy.statement`. Purpose, scope, rules, responsibilities, exceptions, compliance and related documents are `#`
headings in `document.md`, numbered and without page breaks.

`sop`, a standard operating procedure, shows `sop.number` on the right of the label line, `document.title` as
procedure, `document.subtitle` and a facts table: `sop.owner`, `document.version`, `sop.approver`, `sop.effective`
(effective date), `sop.scope` (applies to) and `sop.review` (next review); a fact keeps its label, with an empty value,
when its property is not set. A purpose box shows `sop.purpose`, and tiles `sop.trigger`, `sop.performer` (performed
by), `sop.duration` (time needed) and `sop.frequency`. Scope, responsibilities, prerequisites, procedure, records and
related documents are `#` headings in `document.md`, numbered and without page breaks; procedure steps are an ordered
list.

`job-description`, for hiring and the job advert, shows `job.number` on the right of the label line,
`document.title` as job title, `document.subtitle` and a facts table: `job.department`, `document.date`, `job.manager`
(reports to), `job.location`, `job.type` (employment) and `document.author` (hiring contact); a fact keeps its label,
with an empty value, when its property is not set. A role purpose box shows `job.purpose`, and tiles `job.salary`,
`job.hours`, `job.start` and `job.deadline` (apply by). About us, responsibilities, requirements, what we offer and how
to apply are `#` headings in `document.md`, numbered and without page breaks.

`press-release` shows a press release label with `press.release`, e.g. `For immediate release` or an embargo, beside
the media contact: `press.contact`, `press.phone` and `press.email`, each line left out when its value is not set. Under
an accent rule come `document.title` as headline, `document.subtitle` as subheadline and a dateline with `press.city`
and `document.date`. Headings in `document.md` are numbered, so the body is paragraphs: facts first, quotes as block
quotes, the boilerplate under a bold paragraph, e.g. `**About Acme Corp**`, and a `\#\#\#` end mark; the footer shows
`company.name` and `company.website`.

`cv`, a curriculum vitae, shows `document.title` as name and `document.subtitle` as headline beside contact lines
`cv.email`, `cv.phone`, `cv.location` and `cv.website`, each left out when its value is not set, then a profile box
with `cv.summary`. Its heading styles are unnumbered, so experience, education, skills and languages are `#` headings
without numbers, with a rule under them, and roles and degrees `##` headings; dates and places are plain paragraphs
under them. The footer shows the name and page X / Y, without company.

`newsletter` shows a masthead banner with `document.title` as newsletter name and `newsletter.issue` on the right,
`document.subtitle` as tagline and `newsletter.period` on the right, then an in this issue box with `newsletter.inside`.
Its heading styles are unnumbered, so articles are `#` headings without numbers, with a rule under them, and subheads
`##` headings; quotes are block quotes. The footer shows `company.name`, the newsletter name, the issue and
`newsletter.contact`, e.g. where to send ideas.

`certificate` fills one landscape page with a double page border, every line centered and left out when its value is
not set: `company.name` as issuer, `document.title`, e.g. `Certificate of Completion`, "This certifies that",
`certificate.recipient` on a rule, `document.subtitle` as reason, e.g. `has successfully completed the course`,
`certificate.course` and `certificate.details`. Two signature blocks show `certificate.signer` and `certificate.role`,
`certificate.signer2` and `certificate.role2` under a signature line, followed by `certificate.number` and
`document.date` as award date. There is no header or footer, and `document.md` is usually left empty.

`report`, `manual`, `specification`, `business-plan`, `proposal`, `business-case`, `statement-of-work`, `status-report`,
`status-update`, `executive-status`, `dashboard`, `charter`, `project-plan`, `requirements`, `kickoff`, `schedule`,
`wbs`, `roadmap`, `risk-register`, `risk-assessment`, `risk-response`, `stakeholder-register`, `engagement-plan`,
`issue-log`, `issue-summary`, `escalation`, `change-log`, `change-summary`, `decision-log`, `decision-summary`,
`lessons-register`, `lessons-summary`, `assumptions-log`, `assumptions-summary`, `dependency-log`, `dependency-summary`,
`benefits-register`, `benefits-summary`, `action-log`, `action-summary`, `risk-summary`, `raci`, `communication-plan`,
`budget`, `resource-plan`, `resource-request`, `procurement-plan`, `quality-plan`, `test-plan`, `test-report`,
`change-request`, `phase-gate`, `lessons-learned`, `lessons-workshop`, `retrospective`, `closure-report`, `handover`,
`release-notes`, `incident-report`, `minimal`, `academic`, `memo`, `policy`, `sop`, `job-description`, `press-release`,
`cv`, `newsletter`, `certificate`, `agenda`, `minutes`, `meeting-notes`, `letter`, `invoice`, `quotation`,
`purchase-order`, `delivery-note`, `credit-note`, `proforma-invoice`, `receipt`, `statement`, `payment-reminder`,
`timesheet`, `expense-report`, `contract`, `nda` and `sla` are generated by `docx/tools/make_templates.py`; edit the
script and run it, with no arguments, to change them, instead of editing them in Word. `default` and `hello-world` are
edited in Word.

[docx/tools/README.md](docx/tools/README.md) is a step by step guide to converting an ordinary Word document into a
template: variables, styles, revisions table, table of contents, repacking and testing.

`mdt docx --list-templates`, or `-T`, lists built-in templates with descriptions and user defined templates from
`conf/templates` with their files, each with the variables it uses, read from the template itself; a built-in template
replaced by a user defined one is marked as such.

Every built-in template has a sample document, with every variable it uses set and the content it expects, e.g. line
items tables for commercial documents or numbered clauses and signatures for agreements. `mdt docx --sample <template>
[working-dir]`, or `-S`, writes it to the working directory, created if missing, as a starting point. The working
directory must be empty, the current directory included when none is given, so that sample files never mix with, or
overwrite, existing files:

```
mdt docx --sample invoice my-invoice
mdt docx my-invoice
```

Samples are in [docx/src/main/resources/samples](docx/src/main/resources/samples), one directory per template, with
`document.properties`, `document.md` and, for templates with a revisions table, `revisions.md`. `document.md` starts
with an HTML comment, which is not rendered, in three parts: `Use when`, the situations the template is meant for,
`Value`, what it brings to the business, and `Structure`, what comes from properties and what the document sources hold.
`mdt docx --list-templates` describes each template the same way: what it is, when to use it and what it shows.

A template is a Word document; its body content, e.g. title page, headers, footers and page setup are kept and the
generated content is added at its end. `{{name}}` variables are replaced in any text, including headers, footers and
document metadata, by document properties. Word may split a typed variable over several runs, e.g. after spell
checking; such variables are merged back, with the formatting of their first character, as long as they are in the same
paragraph. A malformed variable is logged as a warning.

Generated content uses template styles, found by style ID or by built-in style name, so templates saved by localized
Word, with style IDs like `Titlu1`, keep their look: `heading 1` to `heading 6`, `List Paragraph`, `No Spacing`, `Quote`
and its linked character style, `Intense Quote`, `Hyperlink` and `Light Shading Accent 1` table style. Styles missing
from template are added with built-in definitions. Top level headings, except the first one, start on a new page only if
the template `heading 1` style has the Word *Page break before* option, from Paragraph, Line and Page Breaks; built-in
`default`, `report`, `manual`, `specification`, `business-plan`, `hello-world`, `letter` and the commercial templates
have it, so their chapters start on a new page, while `proposal`, `business-case`, `statement-of-work`, `status-report`,
`status-update`, `executive-status`, `dashboard`, `charter`, `project-plan`, `requirements`, `kickoff`, `schedule`,
`wbs`, `roadmap`, `risk-register`, `risk-assessment`, `risk-response`, `stakeholder-register`, `engagement-plan`,
`issue-log`, `issue-summary`, `escalation`, `change-log`, `change-summary`, `decision-log`, `decision-summary`,
`lessons-register`, `lessons-summary`, `assumptions-log`, `assumptions-summary`, `dependency-log`, `dependency-summary`,
`benefits-register`, `benefits-summary`, `action-log`, `action-summary`, `risk-summary`, `raci`, `communication-plan`,
`budget`, `resource-plan`, `resource-request`, `procurement-plan`, `quality-plan`, `test-plan`, `test-report`,
`change-request`, `phase-gate`, `lessons-learned`, `lessons-workshop`, `retrospective`, `closure-report`, `handover`,
`release-notes`, `incident-report`, `minimal`, `academic`, `memo`, `policy`, `sop`, `job-description`, `press-release`,
`cv`, `newsletter`, `certificate`, `agenda`, `minutes`, `meeting-notes`, `contract`, `nda` and `sla` flow continuously.
A template without lists, thus without numbering part, is accepted too. Headings are numbered 1, 1.1 and so on, unless
the template `heading 1` style is explicitly unnumbered, with Word numbering instance 0, `<w:numPr><w:numId
w:val="0"/></w:numPr>`, as in built-in `cv`, `newsletter`, `meeting-notes` and `status-update`.

`revisions.md` rows are added to the template table whose Alt Text title, from Word Table Properties, is `revisions`.
Templates without table titles, e.g. derived from the built-in one before it had the title, use their second table. A
template without revisions table is valid: revisions are ignored, with a warning.

## Installation defaults

`conf/defaults.properties` from command line distribution holds installation defaults, applied when not set by
`document.properties` or, for translation settings, by environment variables. The distributed file, from
`cli/src/dist/conf`, has only commented out samples; uncomment and edit them for an installation, e.g.:

```properties
language=ro
OPENAI_BASE_URL=http://llm-server.example/v1
```

Keys are project property names and translation settings environment variable names: `OPENAI_BASE_URL`,
`OPENAI_API_KEY`, `OPENAI_MODEL`, `TRANSLATE_PARALLEL`. A project property set to empty value overrides its default,
e.g. `language=` disables translations. Built-in defaults, used without installation defaults, are neutral: no
translation languages and `http://localhost:8080/v1`, llama.cpp server on its default port. Keep installation specific
values out of `cli/src/dist/conf` and edit them in the installed `conf/`, which `mvn install` never overwrites; see
[Build](#build).

## Build

Requires Java 17 and Maven.

```
mvn install
```

The command line distribution is assembled into `cli/target/build/`, with `bin/mdt.bat`, `conf/` and `lib/`.

To install, set `MDT_HOME` environment variable to the installation directory and add `%MDT_HOME%\bin` to `PATH`.
When `MDT_HOME` is defined, `mvn install` copies `bin/` and `lib/` there, overwriting existing files, but leaves `conf/`
untouched so that installation defaults survive updates. On first install copy `cli/target/build/conf` to `MDT_HOME`
manually. Files are only added or overwritten, never removed, so delete `%MDT_HOME%\lib` before installing a version
with changed library jars.
