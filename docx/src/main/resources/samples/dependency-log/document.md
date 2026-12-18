<!--
Use when: a project needs deliveries from other teams, projects or suppliers, or delivers something others wait for.
Value: hand-offs between teams are agreed and followed up, so a late delivery elsewhere does not surprise the project.
Structure: Landscape pages. Details and summary tiles come from properties; every detail line is hidden when its
  value is not set, while tiles keep their label. Sections are top level headings, numbered by the generator, that
  follow each other without page breaks; dependencies are tables with direction, party, date and status.
-->

# Open dependencies

| ID    | Dependency                                | Direction | Party               | Needed by  | Status   | Owner        |
|-------|-------------------------------------------|-----------|---------------------|------------|----------|--------------|
| P-005 | Payment provider certification            | In        | Payment provider    | 2027-11-12 | Late     | Paul Brown   |
| P-006 | Invoice data feed from billing system     | In        | Finance IT          | 2027-11-19 | At risk  | Paul Brown   |
| P-007 | Service desk scripts for the portal       | Out       | Customer service    | 2027-11-26 | On track | Mary Johnson |
| P-008 | Single sign-on change in customer account | In        | Identity team       | 2027-12-03 | On track | Jane Doe     |

P-005 is forecast late: card payment moves to the second pilot wave unless certification arrives by 2027-11-12.

# Met dependencies

| ID    | Dependency                                | Direction | Party               | Needed by  | Met on     |
|-------|-------------------------------------------|-----------|---------------------|------------|------------|
| P-001 | Cloud tenant and network access           | In        | IT operations       | 2027-08-05 | 2027-08-02 |
| P-002 | Design system components                  | In        | Design agency       | 2027-08-19 | 2027-09-02 |
| P-003 | Tracking API for deliveries               | In        | Logistics IT        | 2027-09-02 | 2027-08-30 |
| P-004 | Pilot customer list for the sales team    | Out       | Sales               | 2027-10-01 | 2027-09-28 |
