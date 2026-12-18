<!--
Use when: presenting analysis, findings or recommendations to management or clients.
Value: a polished report that readers can navigate and that looks the same whoever writes it.
Structure: Cover page, revisions table from revisions.md, table of contents, running header and page X of Y footer.
  Every top level heading starts a new page.
-->

# Summary

Availability stayed above target for the third quarter in a row, while support volume dropped by 12% after the
self-service portal launch.

| Indicator           |  Target | Q2 2026 | Q3 2026 |
|---------------------|--------:|--------:|--------:|
| Availability        |  99.90% |  99.94% |  99.97% |
| Support tickets     |       - |   1,840 |   1,620 |
| Mean time to repair | 4 hours |  3.1 h  |  2.6 h  |

# Availability

## Incidents

- **2026-07-14**, storage controller failure, 38 minutes.
- **2026-09-03**, expired certificate on the API gateway, 12 minutes.

## Actions

Certificate expiry is now monitored, with alerts 30 days ahead.

# Costs

Infrastructure costs grew 4%, in line with the storage growth.
