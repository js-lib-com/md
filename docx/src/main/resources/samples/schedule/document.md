<!--
Use when: planning tasks and dates, and tracking progress against the baseline.
Value: on-time delivery: owners, dependencies and slippage are visible while there is still time to react.
Structure: Landscape pages. Details and summary tiles come from properties; every detail line is hidden when its
  value is not set, while tiles keep their label. Sections are top level headings, numbered by the generator, that
  follow each other without page breaks. Timeline bars are block characters in inline code, four a month; block
  characters have the same width, so bars line up.
-->

# Tasks

| ID  | Task                          | Owner        | Start      | Finish     | Days | Done  |
|-----|-------------------------------|--------------|------------|------------|-----:|------:|
| 1   | Requirements                  | Jane Doe     | 2027-07-01 | 2027-07-30 |   22 | 100%  |
| 2   | Design                        | Mary Johnson | 2027-08-02 | 2027-08-27 |   20 | 100%  |
| 3   | Build portal                  | Paul Brown   | 2027-08-30 | 2027-10-29 |   45 |  80%  |
| 4   | Online payment (CR-007)       | Paul Brown   | 2027-10-11 | 2027-11-19 |   30 |  15%  |
| 5   | Pilot with ten customers      | Mary Johnson | 2027-11-05 | 2027-12-03 |   21 |   0%  |
| 6   | Launch and handover           | Jane Doe     | 2027-12-06 | 2027-12-31 |   20 |   0%  |

# Milestones

| Milestone                  | Planned    | Forecast   | Status      |
|----------------------------|------------|------------|-------------|
| Design approved            | 2027-08-27 | 2027-08-27 | Done        |
| Pilot start                | 2027-11-05 | 2027-11-05 | On track    |
| Launch to all customers    | 2027-12-31 | 2027-12-31 | On track    |

# Timeline

| Task                     | July to December 2027, four blocks a month |
|--------------------------|--------------------------------------------|
| Requirements | `████░░░░░░░░░░░░░░░░░░░░` |
| Design | `░░░░████░░░░░░░░░░░░░░░░` |
| Build portal | `░░░░░░░█████████░░░░░░░░` |
| Online payment (CR-007) | `░░░░░░░░░░░░░░██████░░░░` |
| Pilot | `░░░░░░░░░░░░░░░░████░░░░` |
| Launch and handover | `░░░░░░░░░░░░░░░░░░░░████` |
