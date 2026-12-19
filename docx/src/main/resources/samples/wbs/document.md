<!--
Use when: planning a project, to break the whole scope into work packages that can be estimated, assigned and tracked.
Value: nothing is forgotten or done twice: every deliverable has a work package, an owner, an estimate and a cost.
Structure: Landscape pages. Details and summary tiles come from properties; every detail line is hidden when its value
  is not set, while tiles keep their label. Sections are top level headings, numbered by the generator, that follow
  each other without page breaks; the WBS is a table with codes and the dictionary a table of work package details.
-->

# Work breakdown

| Code  | Work package                | Owner        | Effort, days |   Cost, EUR | Deliverable            |
|-------|-----------------------------|--------------|-------------:|------------:|------------------------|
| **1** | **Project management**      | Jane Doe     |       **30** |  **21,000** |                        |
| 1.1   | Planning and control        | Jane Doe     |           20 |      14,000 | Project plan, schedule |
| 1.2   | Steering and reporting      | Jane Doe     |           10 |       7,000 | Status reports         |
| **2** | **Design**                  | Mary Johnson |       **55** |  **38,500** |                        |
| 2.1   | Requirements                | Mary Johnson |           15 |      10,500 | Business requirements  |
| 2.2   | UX design and prototypes    | Mary Johnson |           30 |      21,000 | Approved design        |
| 2.3   | Architecture                | Paul Brown   |           10 |       7,000 | Architecture decision  |
| **3** | **Build**                   | Paul Brown   |      **140** |  **98,000** |                        |
| 3.1   | Shipment tracking           | Paul Brown   |           55 |      38,500 |                        |
| 3.2   | Invoices and payment        | Paul Brown   |           50 |      35,000 |                        |
| 3.3   | Customer accounts           | Paul Brown   |           35 |      24,500 | Release candidate      |
| **4** | **Test**                    | Mary Johnson |       **45** |  **31,500** |                        |
| 4.1   | System and integration test | Paul Brown   |           30 |      21,000 |                        |
| 4.2   | User acceptance test        | Mary Johnson |           15 |      10,500 | Test report            |
| **5** | **Launch**                  | Jane Doe     |       **40** |  **28,000** |                        |
| 5.1   | Data migration              | Paul Brown   |           15 |      10,500 |                        |
| 5.2   | Go-live and hypercare       | Jane Doe     |           15 |      10,500 | Live portal            |
| 5.3   | Handover to operations      | Jane Doe     |           10 |       7,000 | Signed handover        |
|       | Contingency                 |              |              |      23,000 |                        |
|       | **Total**                   |              |      **310** | **240,000** |                        |

Effort is costed at the blended rate of EUR 700 a day; contingency is held by the sponsor.

# WBS dictionary

| Code | Scope                                                                                | Done when                                               |
|------|--------------------------------------------------------------------------------------|---------------------------------------------------------|
| 2.2  | Clickable prototypes for tracking, invoices and payment, tested twice with customers | Design approved by sponsor; accessibility review passed |
| 3.1  | Live tracking page for all three carriers, desktop and mobile                        | All tracking requirements pass system test              |
| 4.2  | Acceptance test by ten customers and the service desk                                | No open priority 1 or 2 defects                         |
| 5.2  | Launch, then two weeks of daily checks with the support team                         | Two weeks live without a priority 1 defect              |
