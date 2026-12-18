<!--
Sample for the minimal template: compact title block, no cover page, centered page numbers.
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
