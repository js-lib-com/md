<!--
Use when: reporting the risk register to a steering group each month, without reading every risk.
Value: the board sees whether exposure grows or shrinks, which risks need its help, and how much contingency is left.
Structure: Details and tiles come from properties; every detail line is hidden when its value is not set, while tiles
  keep their label. Sections are top level headings, numbered by the generator, that follow each other without page
  breaks; top risks and closed risks are tables.
-->

# Top risks

| ID  | Risk                                         | Score  | Owner      | Response                        | Trend  |
|-----|----------------------------------------------|:------:|------------|---------------------------------|--------|
| R02 | Launch slips into January peak season        | **15** | Jane Doe   | Weekly review; drop pickups     | Rising |
| R06 | Payment gateway certification takes too long | **12** | Paul Brown | Start certification in November | New    |
| R01 | Carrier C has no tracking interface by pilot | 9      | John Smith | Daily file agreed as fallback   | Down   |

R06 came with approved change CR-007; its response is overdue because the sandbox problem in escalation ESC-003
blocks the certification tests.

# Closed this period

| ID  | Risk                            | Closed     | Reason                                 |
|-----|---------------------------------|------------|----------------------------------------|
| R05 | Accessibility issues found late | 2027-10-15 | Design passed the accessibility review |

# Outlook

Exposure is stable: R01 is lower now that a fallback is agreed, while R06 is new. R03, customers still phoning the
service desk, became issue IS-004 and is followed in the issue log.
