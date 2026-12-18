<!--
Use when: a project must agree how quality is defined, checked and accepted before delivery starts.
Value: less rework and fewer acceptance disputes: targets, criteria and reviews are agreed in advance.
Structure: Plan facts and quality target tiles come from properties; a missing fact value leaves its cell empty and
  a missing target leaves its tile empty, labels kept. Sections are top level headings, numbered by the generator,
  that follow each other without page breaks.
-->

# Quality objectives

Customers track shipments and pay invoices without calling the service desk, on any device, with assistive technology.

# Acceptance criteria

| Deliverable | Criterion                                 | Method    | Accepted by  |
|-------------|-------------------------------------------|-----------|--------------|
| Design      | Screens signed off, WCAG 2.2 AA contrast  | Review    | Mary Johnson |
| Tracking    | All tests pass, no critical defects       | Test run  | Linda Green  |
| Payment     | Provider certification passed             | Audit     | Paul Brown   |
| Performance | 95% of pages load under 2 seconds         | Load test | Peter Brown  |
| Pilot       | Customer satisfaction 4 of 5 or better    | Survey    | John Smith   |

# Reviews and audits

| Review                       | When                    | Participants                         |
|------------------------------|-------------------------|--------------------------------------|
| Design review                | End of design phase     | Design agency, service desk, quality |
| Code review                  | Every change            | Two developers                       |
| Phase gate quality audit     | End of each phase       | Quality lead, project manager        |

# Defect management

1. Testers log defects with severity: critical, major or minor.
2. Critical defects are fixed before the next build; major defects before release.
3. The quality lead reports open defects by severity in the weekly status report.
