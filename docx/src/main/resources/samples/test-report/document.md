<!--
Use when: a test cycle or test phase ends and the sponsor must decide whether the release moves on or goes live.
Value: a go or no-go decision on facts: results against the exit criteria, open defects and a clear recommendation.
Structure: Details and tiles come from properties; every detail line is hidden when its value is not set, while
  tiles keep their label. Sections are top level headings, numbered by the generator, that follow each other without
  page breaks; results and defects are tables, with right aligned counts.
-->

# Results

| Level             | Cases | Passed | Failed | Blocked | Comment                                    |
|-------------------|------:|-------:|-------:|--------:|--------------------------------------------|
| System test       |   150 |    133 |     11 |       6 | Payment provider sandbox down             |
| Load test         |    10 |      8 |      1 |       1 | Invoice list slow above 600 users          |
| **Total**         | **160** | **141** | **12** | **7** |                                          |

Exit criteria not met: 7 cases blocked, 88% passed against 95%, 3 high defects open.

# High defects

| ID     | Defect                                        | Severity | Owner      | Fix by     |
|--------|-----------------------------------------------|----------|------------|------------|
| DF-031 | Invoice list slow above 600 users             | High     | Paul Brown | 2027-12-23 |
| DF-034 | Login loops after the session expires         | High     | Paul Brown | 2027-12-23 |
| DF-038 | Tracking map shows wrong time zone            | High     | Paul Brown | 2028-01-03 |

# Sign-off

| Role        | Name       | Decision            | Signature | Date       |
|-------------|------------|---------------------|-----------|------------|
| Test lead   | Paul Brown | Recommend cycle 2   | <br>      | 2027-12-20 |
| Sponsor     | John Smith | Approved            | <br>      | 2027-12-21 |
