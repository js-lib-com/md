<!--
Use when: a formal document has no more specific template, e.g. a policy, procedure, study or internal guide.
Value: a controlled document out of the box: cover, revision history and table of contents without manual layout.
Structure: Cover page, revisions table, table of contents and running header. Every top level heading starts a new
  page. Update fields in Word, or run update-fields.ps1, to build the table of contents.
-->

# Introduction

Acme Backup Server keeps versioned copies of files from any number of client hosts. This guide covers a single server
installation; see the *Administration Guide* for clusters.

## Requirements

| Resource   | Minimum | Recommended |
|------------|--------:|------------:|
| CPU cores  |       2 |           4 |
| Memory, GB |       4 |          16 |
| Disk, GB   |     100 |       2,000 |

# Installation

1. Download the package for your distribution.
2. Install it with the package manager:

       sudo apt install ./acme-backup-server_4.2_amd64.deb

3. Start the service and enable it at boot.

> **Note:** the installer creates the `acme` system user; do not run the server as root.

# Verification

Open `https://localhost:8443` and sign in with the administrator password printed by the installer.
