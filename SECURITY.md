# Security policy

## Reporting a vulnerability

Please do not open a public issue for a security problem.

- Preferred: use GitHub's **private vulnerability reporting** (the "Report a vulnerability" button
  on the Security tab of this repository).
- Or write to **contact@intracherche.fr** with "SECURITY" in the subject.

Include the version, what you did, and what you saw. A proof of concept helps but is not required.
We acknowledge a report within a few working days, and tell you when it is fixed. Please give us
a reasonable time to ship a fix before you disclose it publicly; we credit reporters who wish it.

## Supported versions

Fixes are made on the latest release. Older releases are not patched.

## Scope

In scope: the application, the Python services and the installation scripts in this repository.
Out of scope: findings that need an already-compromised server or administrator account, and
weaknesses in third-party software we only depend on (report those upstream).

## Known scanner findings

**OpenSSF Scorecard, "Pinned-Dependencies" (`distribution/install.sh`, the `uv pip install` of the Python services).**
Scorecard asks for a hash on every package installed with pip. We have chosen not to add them.
This command installs the services *offline*, from the wheel files bundled in the release archive
(`--offline --no-index --no-deps --find-links`): nothing is downloaded at install time. The versions
are pinned exactly, from each service's `uv.lock`, which does carry hashes where the wheels are fetched
at build time. The wheels reach the server inside the archive, so their integrity rests on the archive's
SHA-256 checksum and signature. Per-wheel hashes would add little here and would change the build and
the installer. We will revisit this if the installer ever downloads packages.
