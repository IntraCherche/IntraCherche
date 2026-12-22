# Architecture notes

A map of the code for someone about to change it. It describes what is where and how a document
travels; it is not a reference for every setting (see `doc/INSTALL.md`, in French, and the comments
in `src/main/resources/config/application.yaml`).

## The pieces

| Piece | Where | Role |
|---|---|---|
| Application | `src/main/java/eu/intracherche/intracherche/` | Spring Boot 4, Java 21. Scans shares, indexes, serves the API and the web interface |
| Web interface | `src/ui-vue/` | Vue 3 + Vite + Pinia. `npm run build` writes into `src/main/resources/static/`, which is not versioned |
| Search index | `src/main/resources/solr/configset/`, `solr/` | Apache Solr 9, one core per index declared in `indexes.yaml` |
| Embedding service | `embedding-service/` (port 8002) | Turns text into vectors for semantic search (ONNX, `multilingual-e5-base`) |
| Reranker service | `reranker-service/` (port 8003) | Re-scores candidate passages for Sherlock (`bge-reranker-v2-m3`) |
| OCR service | `ocr-service/` (port 8000) | Reads scanned pages (RapidOCR) |
| NER service | `ner-service/` (port 8001) | Finds place names (spaCy) |
| Language model | Ollama (port 11434) | Answers Sherlock's questions |
| Installer | `distribution/` | Builds and installs the archives (`build-distrib.sh`, `install.sh`) |
| End-to-end checks | `e2e/` | Smoke test and a throwaway Keycloak for SSO |

The Java application starts and supervises the four Python services itself
(`process/PythonServiceManager.java`). Each service has its own `pyproject.toml` and `uv.lock`; the
versions in the lock files are the ones that ship.

The language model, the reranker and the OCR can also run on a separate GPU machine
(`llm.ollamaUrl` or `llm.gpuUrl`, `reranker.pythonUrl` or `reranker.gpuUrl`, `ocr.gpuUrl`); with a
`gpuUrl` the application falls back to the local service while the GPU node does not answer.

## Packages of the Java application

| Package | What is in it |
|---|---|
| `app` | Start-up order and shutdown (`ApplicationOrchestrator`, `ApplicationLifecycle`) |
| `config` | Binding of `application.yaml` and `indexes.yaml`, the configuration checks and the admin editors |
| `discovery` | Listing files on SMB shares (`SmbjScanner`, `SmbClientManager`) |
| `registry` | The SQLite file registry: one row per file seen, with its state |
| `queues`, `schedulers`, `selection` | What to index next, and when; fair interleaving between indexes |
| `indexing` | Parsing (`parser`), the pipeline stages (`pipeline`), enrichment (`enrichment`), the workers, errors and outage handling |
| `services` | Clients of Solr, the embedding, reranker, OCR and NER services; cleanup of vanished files |
| `security` | Directory login, group resolution, per-file access rights (`acl`), which index a user may see |
| `web` | REST controllers (`/api/...`): search, admin, authentication, alerts |
| `sherlock` | The librarian: retrieval, prompt, language-model client, quote verification |
| `alerts` | Saved searches and their notifications (bell and e-mail) |
| `audit` | The audit trail |
| `process` | Starting Solr and the Python services |
| `common` | Shared constants, MIME categories, the Solr query syntax guard |

## How a document gets indexed

1. **Discovery.** `discovery` lists each share declared in `indexes.yaml`. New, changed and deleted
   files are recorded in the registry.
2. **Selection.** The scheduler picks the next files to process; `selection` makes sure one big
   index does not starve the others.
3. **Parsing.** `indexing/parser` extracts text, using Apache Tika, with dedicated extractors for
   Word, spreadsheets, presentations, e-mail and PDF pages. Text is cut into chunks by `TextChunker`.
4. **Enrichment.** Language detection, place names (NER), OCR for pages without text, and the vectors
   from the embedding service. Each is a `DocumentEnricher`; the pipeline is
   `ParsingStage` → `EnrichmentStage` → `IndexingStage`.
5. **Storage.** The result goes into the Solr core of the index, together with the file's access
   tokens (the SIDs allowed to read it) and deny tokens (the SIDs refused), both read from the
   share's permissions.

If a service is down, the file is not lost: `indexing/outage` and the registry state make the
application wait and retry instead of indexing a file without its OCR or vectors.

## How a search is answered

1. The browser calls `/api/...` (`web/SearchController`) with a session cookie.
2. The user's identity and groups come from the directory (`security`). Only the indexes the user
   may see (`visibleToGroups`) are queried, and the Solr query always carries the user's own
   identifiers (their SID and those of their groups), matched against the allow and deny tokens, so a
   document they may not read cannot match. This filter is the most important line of
   defence of the product: changes in `security/` and `SearchAccessControl` deserve extra care and a
   test.
3. When the embedding service is enabled, Solr answers with a hybrid of keyword (BM25) and vector
   (kNN) search merged by reciprocal rank fusion; otherwise with keywords only, and the interface
   says why. `web` builds snippets, spelling
   suggestions and completions.

## How Sherlock answers

1. The question is searched like above, but with a wider net; candidate pages are then re-scored by
   the reranker service.
2. The best passages go into a prompt for the model, which streams its answer from Ollama.
3. `QuoteVerifier` checks that every quotation of the answer is in the passages the model was given,
   and in the one it is cited from; a quotation found nowhere is flagged. Questions run through a queue, so a slow model
   cannot take the server down.

## Configuration

`application.yaml` holds server-wide settings, `indexes.yaml` the indexes. Both are shipped as
templates in `src/main/resources/config/` and live in `/etc/intracherche/` on an installed server.
A setting that the code does not read is a bug: `SettingsCatalogConsumedTest` and
`SettingsRoundTripTest` check that every setting offered in the admin panel is really consumed and
survives being saved. When you add a setting, add it to the catalogue so those tests cover it.

## Tests

Run them with `mvn test`. About ten test classes need a service that may not be there (a demo Solr
core, the embedding, reranker or NER service, Ollama) and skip themselves with a JUnit assumption
when it is unreachable, so the others run anywhere. The list of the skipped ones is visible in the
Maven output. Some integration tests query a private demo corpus and are not in the public
repository.

For a first contribution, the easiest tests to write are unit tests on the parsers
(`indexing/parser`) and on pure functions such as `TextChunker` or `SolrQuerySyntaxGuard`: they need
no service at all.

## Conventions

- Java: 4 spaces, one class per file, `log` for the SLF4J logger.
- Vue and TypeScript: 2 spaces, `<script setup lang="ts">`.
- Python: 4 spaces, FastAPI. Do not add a heavy dependency lightly: the services install offline
  from the wheels in the archive, and `torch` is only in the reranker.
- A user-visible change gets one short line in `CHANGELOG.md` (French, one sentence).
- The server's logs go to the fixed path `/var/log/intracherche`.
