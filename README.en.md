# IntraCherche

**Find any document, without any data leaving your organisation.**

IntraCherche is a self-hosted, offline document search engine for SMB file shares (Windows or
Samba) with Active Directory (Microsoft or Samba AD). No Windows Server is required, so it fits into
a Linux-only environment. It is built for French-speaking organisations: the user interface and most
of the documentation are in French. This page, the [architecture notes](doc/ARCHITECTURE.md),
[`CONTRIBUTING.md`](CONTRIBUTING.md) and [`SECURITY.md`](SECURITY.md) are in English.
The full reference, including installation, is the French [`README.md`](README.md).

Licence: [EUPL 1.2](LICENSE). No licence key, no user limit, no expiry date.

## What it does

- **Full-text and semantic search** over PDF, Word, Excel, PowerPoint, OpenDocument, e-mail and
  plain-text files. Scanned pages are read by OCR and found like any other text.
- **Respects access rights.** A user only sees documents their Active Directory groups and the file's
  own permissions allow. A document a user may not read is never shown to them.
- **Sherlock**, a librarian assistant: ask a question in French, get a written answer built from your
  documents, with the quoted passages checked against the source text. It runs locally on
  [Ollama](https://ollama.com); nothing is sent to an outside service.
- **Works offline.** No cloud service, no telemetry. Updates are an archive that your administrator
  verifies, never automatic.

## Current scope

- The only supported source is an **SMB share**, read with a service account. Local directories and
  other protocols are not supported in production.
- Sign-in goes through Active Directory over LDAPS (OpenID Connect login is also available).
  OpenLDAP or FreeIPA on their own are not enough.
- Access rights are Windows-style ACLs, so a Samba file server must store them
  (`vfs objects = acl_xattr`).
- Production installs target **Debian 13 (x86-64)**, from a prebuilt archive, with no Internet access
  on the server.
- Releases are published as source only. You can build the archives yourself
  (`./distribution/build-distrib.sh`, see the French README); prebuilt, signed archives come with
  the paid support offer.

## How it fits together

```
 SMB shares ──▶ Spring Boot application ──▶ Apache Solr (one core per index)
                 │   ▲                           ▲
                 │   └── search / admin / Sherlock API ◀── Vue 3 web interface
                 ├──▶ embedding service  (:8002)  semantic vectors (ONNX)
                 ├──▶ reranker service   (:8003)  re-scores passages for Sherlock
                 ├──▶ OCR service        (:8000)  scanned pages
                 ├──▶ NER service        (:8001)  place names
                 └──▶ Ollama             (:11434) the language model
```

A Java application (Spring Boot) does the work and starts the four small Python (FastAPI) services
itself. Details are in [`doc/ARCHITECTURE.md`](doc/ARCHITECTURE.md).

## Building and testing

You need JDK 21, Maven and Node.js (20.19 or later in the 20 series, or 22.12+).

```bash
(cd src/ui-vue && npm ci && npm run build)   # the web interface, into src/main/resources/static/
mvn clean install                            # compiles and runs the tests
```

Tests that need a running Solr demo core, the Python services or an Ollama server are **skipped**
when that service cannot be reached. To run the language
model tests, point them at an Ollama server with `-Dsherlock.ollamaUrl=http://host:11434`.

Running the whole application from source needs Solr, the Python services and Ollama as well. The
simplest route is to install an archive and then run the Java application from your checkout; the
French README describes the local settings files (`config/application-local.yaml`,
`config/indexes-test.yaml`, both git-ignored).

## Contributing

Read [`CONTRIBUTING.md`](CONTRIBUTING.md) first: open an issue before a larger change, and sign off
your commits (`git commit -s`).

The project has **one maintainer**, so reviews can take a few days. Good places to start, because
they do not touch the core: installer and documentation improvements, tests for a file parser, and
translations. Issues labelled
[`good first issue`](https://github.com/IntraCherche/IntraCherche/labels/good%20first%20issue) are
chosen for that. Security problems: do not open a public issue; see [`SECURITY.md`](SECURITY.md).
