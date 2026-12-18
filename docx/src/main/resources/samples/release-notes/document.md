<!--
Use when: a product or system version is released to users, customers or operations.
Value: smooth upgrades: users learn what changed, what was fixed and what to watch for.
Structure: Product, version and release details come from properties; every detail line is hidden when its value is
  not set. Sections are top level headings, numbered by the generator, that follow each other without page breaks;
  fixed issues are a table.
-->

# New features

- **Immutable backups.** Backup sets can be locked for a retention period, so that they cannot be changed or deleted,
  even by administrators.
- **Restore preview.** File contents are shown before restoring, for text, PDF and image files.

# Improvements

- Incremental backups of large virtual disks are up to 40% faster.
- The web console remembers filters and column order per user.

# Fixed issues

| Issue   | Description                                                |
|---------|------------------------------------------------------------|
| ABS-512 | Scheduler started two jobs at once after a server restart. |
| ABS-519 | Restore to a network share failed for paths over 260 characters. |
| ABS-527 | E-mail reports showed sizes in bytes instead of GB.        |

# Known issues

- Restore preview does not show password protected PDF files; restore them to view them.

# Upgrade

Version 4.3 upgrades 4.1 and 4.2 servers in place; settings and backup sets are kept.

1. Back up the server configuration from **Settings > Export**.
2. Install the new package; the service restarts automatically.
3. Check the version on the **About** page.

> Clients older than 4.0 cannot back up to a 4.3 server; upgrade them first.
