<!--
Use when: users or operators need instructions for a product, system or procedure.
Value: fewer support calls: users find answers quickly through the table of contents and chapter headers.
Structure: Cover page comes from properties; the table of contents is filled when Word updates fields, e.g. by
  update-fields.ps1 or Update Table. Chapters are top level headings, each on a new page, and their title is
  repeated in the page header. Block quotes are note boxes.
-->

# Getting started

Acme Backup Server keeps versioned copies of the files of every computer in your organization. This manual explains
how to back up, restore and monitor files from the web console.

## Signing in

1. Open `https://backup.example.com` in your browser.
2. Enter your user name and password.
3. Select **Sign in**.

> **Note:** after five failed attempts your account is locked for 15 minutes.

## The web console

| Area      | Use                                           |
|-----------|-----------------------------------------------|
| Dashboard | Status of the last backups and free space     |
| Computers | Computers protected and their backup sets     |
| Restore   | Search and restore files and folders          |
| Reports   | Daily and weekly reports, sent by e-mail      |

# Backing up

Backups run automatically, every day at 22:00, for every computer with the backup agent installed.

## Running a backup now

1. Select **Computers** and the computer to back up.
2. Select **Back up now**.

The backup runs in the background; its progress is shown on the dashboard.

## Excluding files

Add patterns to the exclusion list of a backup set, one per line, e.g.:

    *.tmp
    Downloads/

> **Tip:** exclude large folders that can be downloaded again, e.g. installation packages.

# Restoring

## Restoring files

1. Select **Restore** and search for the file name.
2. Select the version to restore; **Preview** shows its content.
3. Select **Restore to original location** or **Download**.

## Restoring a whole computer

Use the recovery media and follow the *Disaster Recovery Guide*.

# Troubleshooting

| Problem                          | Solution                                              |
|----------------------------------|-------------------------------------------------------|
| Backup status *Missed*           | Check that the computer was on at backup time.        |
| Backup status *Failed*           | Open the backup log from the dashboard for details.   |
| Restore is slow                  | Restore fewer files at once or use **Download**.      |

> **Note:** contact support@acme.example with the backup log attached if a problem persists.
