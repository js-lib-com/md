<!--
Use when: identifying and tracking what could go wrong, with likelihood, impact and response.
Value: fewer surprises: risks get owners and responses before they turn into issues.
Structure: Landscape pages. Details and summary tiles come from properties; every detail line is hidden when its
  value is not set, while tiles keep their label. Sections are top level headings, numbered by the generator, that
  follow each other without page breaks; the register is a table.
-->

# Open risks

| ID  | Risk                                         | Likelihood | Impact | Score  | Owner        | Response                         | Status      |
|-----|----------------------------------------------|:----------:|:------:|:------:|--------------|----------------------------------|-------------|
| R01 | Carrier C has no tracking interface by pilot | 4          | 4      | **16** | John Smith   | Agree date; else daily file      | In progress |
| R02 | Launch slips into January peak season        | 3          | 5      | **15** | Jane Doe     | Weekly review; drop pickups      | Monitoring  |
| R03 | Customers keep phoning the service desk      | 3          | 3      | 9      | Mary Johnson | Desk points callers to portal    | Planned     |
| R04 | Invoice downloads overload billing database  | 2          | 4      | 8      | Paul Brown   | Serve invoices from nightly copy | In progress |
| R05 | Accessibility issues found late              | 2          | 2      | 4      | Mary Johnson | Review at design approval        | Done        |

Likelihood and impact from 1, very low, to 5, very high; score is likelihood times impact: **12 or more** high, 6 to 11
medium, 5 or less low.

# Closed risks

| ID  | Risk                                      | Closed     | Reason                                         |
|-----|-------------------------------------------|------------|------------------------------------------------|
| R00 | Hosting contract not signed before build  | 2027-08-12 | Contract signed                                |
