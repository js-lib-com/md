<!--
Use when: a short document, note or draft needs clean formatting without cover page or revisions.
Value: fast, uncluttered output where the content matters more than formal document control.
Structure: Compact title block, no cover page, centered page numbers.
-->

# New features

- Incremental backups of open database files.
- Restore preview, with file contents shown before restoring.

# Fixed issues

| Issue   | Description                                       |
|---------|---------------------------------------------------|
| ABS-412 | Scheduler skipped jobs after daylight saving time. |
| ABS-430 | Large restores failed on FAT32 targets.           |

# Upgrade

Stop the service, install the new package and start the service again; settings are kept.
