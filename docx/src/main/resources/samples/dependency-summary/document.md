<!--
Use when: reporting the dependency log to a steering group each month, when other teams or suppliers deliver to the
  project or wait for it.
Value: most delays come from outside the team; the summary shows what the project waits for, what others wait for,
  and what is late.
Structure: Details and tiles come from properties; every detail line is hidden when its value is not set, while tiles
  keep their label. Sections are top level headings, numbered by the generator, that follow each other without page
  breaks; dependencies to watch and met dependencies are tables.
-->

# Dependencies to watch

| ID    | Dependency                          | Party             | Needed by  | Status   |
|-------|-------------------------------------|-------------------|------------|----------|
| P-005 | Payment provider certification      | Provider          | 2027-11-12 | Late     |
| P-006 | Invoice data feed from billing      | Finance IT        | 2027-11-19 | At risk  |
| P-007 | Service desk scripts                | Customer service  | 2027-11-26 | On track |

# Met dependencies

| ID    | Dependency                          | Party             | Needed by  | Met on     |
|-------|-------------------------------------|-------------------|------------|------------|
| P-002 | Design system components            | Design agency     | 2027-08-19 | 2027-09-02 |
| P-004 | Pilot customer list for sales       | Sales             | 2027-10-01 | 2027-09-28 |

# Outlook

P-005 is late and blocks card payment testing; ESC-003 asks the sponsor to decide by 2027-11-03.
