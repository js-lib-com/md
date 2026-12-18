<!--
Use when: a project takes decisions on scope, design or suppliers that others must follow or may question later.
Value: decisions stay taken: what was decided, why, by whom and which options were dropped is on record.
Structure: Landscape pages. Details and summary tiles come from properties; every detail line is hidden when its
  value is not set, while tiles keep their label. Sections are top level headings, numbered by the generator, that
  follow each other without page breaks; decisions are tables with the rationale and the options not chosen.
-->

# Pending decisions

| ID    | Decision needed                         | Raised     | Options                                     | Decide by  | Owner        |
|-------|-----------------------------------------|------------|---------------------------------------------|------------|--------------|
| D-007 | Payment provider for card payment       | 2027-10-08 | Provider A, provider B, bank gateway        | 2027-10-27 | Paul Brown   |
| D-008 | Pilot customers for online payment      | 2027-10-22 | Waiting list, key accounts                  | 2027-11-12 | Mary Johnson |

# Decisions taken

| ID    | Decision                                    | Date       | Rationale                                           | Not chosen               | Decided by |
|-------|---------------------------------------------|------------|-----------------------------------------------------|--------------------------|------------|
| D-001 | Responsive web pages, no mobile app         | 2027-07-22 | One code base; 80% of visits come from phones      | Native mobile app        | Steering   |
| D-002 | Single sign-on with customer accounts       | 2027-07-22 | Customers already have accounts; fewer passwords     | Separate portal login    | Steering   |
| D-003 | Host in the company cloud tenant            | 2027-08-05 | Security approved; hosting under existing contract   | Agency hosting           | Sponsor    |
| D-004 | Pilot starts two weeks later                | 2027-08-19 | Design agency late; protects testing time           | Smaller pilot scope      | Sponsor    |
| D-005 | Tracking first, invoices second             | 2027-09-02 | Most service desk calls ask about deliveries        | Both in one release      | Steering   |
| D-006 | Card payment in this release                | 2027-10-08 | Revisits D-005 scope; customers asked in the pilot  | Next release             | Steering   |
