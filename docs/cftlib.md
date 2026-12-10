# RSE CFT lib
This page provides instructions on how to develop and test `prl-cos-api` in a local development
environment using [cftlib](https://github.com/hmcts/rse-cft-lib). AAT is used to provide some of the dependent services. As a consequence, the local environment
will only work when the AAT environment is available.
See this [page](https://hmcts.github.io/cloud-native-platform/environments/auto-shutdown.html) for details of AAT availability.

An `.aat-env` file is needed to provide the environment variables required to point services at AAT.
As these include Azure secrets, it is not stored in Git.
If the file is not already present then it is downloaded automatically when the local development environment is started.


## Limitations
Hearings are not currently supported.

The bulk-scan launcher supports attachment testing without Work Allocation
tasks. Full Work Allocation testing requires the separate WA setup.

## Prerequisites
1. Java 21.
2. The [prl-ccd-definitions](https://github.com/hmcts/prl-ccd-definitions) repository must be cloned in the same parent directory as `prl-cos-api`.
3. The `prl-ccd-definitions` setup tasks must have been run: `yarn install` and `yarn reset-ccd-submodule`. This also initialises the pinned upstream bulk-scan definitions submodule.
4. You must be connected to the VPN.
5. Docker must be running.
6. [jq](https://jqlang.org/) must be installed.

## Setup
The first time cftlib is run it needs to download Docker images from the Azure Registry. You must therefore login
to Azure as follows:
```bash
az acr login --name hmctsprod --subscription DCD-CNP-Prod
az acr login --name hmctsprivate --subscription DCD-CNP-Prod
```

## Running
```bash
./gradlew bootWithCCD
```
# run in debugger with
```bash
./gradlew bootWithCCD --debug-jvm
```
or set up a gradle Run configuration in Intellij with:
Run to 'Local Machine', Run cmd 'bootWithCCD', Gradle project 'prl-cos-api'
then Run or Debug


This will start `prl-cos-api` along with CCD common components and Docker containers for
ExUI, PostgreSQL, Elasticsearch and Logstash.

| Application         | URL                                                |
|---------------------|----------------------------------------------------|
| Manage Cases        | http://localhost:3000                              |
| Manage Organisation | http://localhost:3001                              |
| Elasticsearch       | http://localhost:9200/prlapps_cases-000001/_search |
| PostgreSQL          | localhost:6432                                     |

## Importing CCD definitions
The [prl-ccd-definitions](https://github.com/hmcts/prl-ccd-definitions) are imported automatically on cftlib startup.

The normal `bootWithCCD` command imports the main Private Law definition.

If you need to re-import the definitions without restarting cftlib, you can do so by running:
```bash
./bin/cftlib/import-ccd-definitions.sh
```

You will need the following environment variables set:
- PRL_COS_CLIENT_SECRET_AAT
- CCD_IMPORT_USERNAME_AAT
- CCD_IMPORT_PASSWORD_AAT

## Optional bulk-scan attachment journey

To create exception records and attach their scanned PDFs to local cases, use
this command instead of `bootWithCCD`:

```bash
./gradlew bootWithCCDBulkScan
```

In IntelliJ, use `bootWithCCDBulkScan` as the Gradle run command. Stop the current
CFTLib run before switching between startup options.

This starts the normal local services plus bulk-scan-orchestrator on
`http://localhost:8582`, its PostgreSQL database and a local ActiveMQ broker. It imports the
Exception Record definition with its attachment callback pointing to that local
orchestrator. CCD and CDAM allow the orchestrator's service identity only for
this startup option. Normal `bootWithCCD` does not start these extra containers.

This launcher disables XUI's WA feature and sets `WA_SUPPORTED_JURISDICTIONS`
to `NONE`, so its event task checks do not call the separate WA API. No WA
checkout or Camunda setup is required for attachment testing. The real
orchestrator, CCD and COS callbacks still run, including case access checks.
This setup does not test WA task creation or completion. Normal `bootWithCCD`
keeps its existing WA settings.

The first run needs access to the `bulk-scan-aat` Azure Key Vault, as well as the
VPN and registry login described above. The script automatically loads the AAT
bulk-scan IDAM credentials into `build/cftlib/bulk-scan.json`. This file is ignored
by Git and readable only by its owner. JSON preserves special characters in
credentials; Compose receives the values directly as environment variables and
the PDF helper reads the same cache. The old `.env` cache is no longer used, so
the first launch after this change fetches credentials again. No extra
configuration file needs to be created manually. Case data stays in local CCD;
authentication and document storage use AAT, as in the existing CFTLib setup.

The local credential regression checks use synthetic values, mocked Key Vault
commands and Compose configuration rendering; they do not start containers or
contact IDAM:

```bash
node --test bin/cftlib/bulk-scan-credentials.test.mjs
```

Create the record through scan-envelope ingestion, as the production
orchestrator does. Do not create it manually in XUI for this test:

```bash
node bin/cftlib/create-exception-record.mjs /path/to/test.pdf
```

The helper uploads the PDF through local CDAM using the bulk-scan processor
service identity and sends a production-format scan envelope to the local
queue. The unmodified orchestrator parses the envelope, calls its real
`ExceptionRecordMapper` and creates the CCD exception record. Its reference and
XUI link are printed. The helper never constructs CCD case data or patches
missing fields in a record. Its input envelope is saved under
`build/bulk-scan/envelopes/`.

The sample envelope uses the production `EXCEPTION` classification with no OCR
or payments, which creates a holding record directly. The classification is
copied into the record by the real mapper; no local dropdown or default is
added. To test another scenario or missing input fields, send a prepared
envelope unchanged:

```bash
node bin/cftlib/create-exception-record.mjs --envelope /path/to/envelope.json
```

Then, in XUI at `http://localhost:3000`:

1. Sign in with an AAT test user authorised for both the exception record and
   the target PRL case. The user needs `caseworker-privatelaw-bulkscan` plus an
   access profile permitting access to the target case and its `attachScannedDocs`
   event; the bulk-scan IDAM roles alone do not grant PRL case access.
2. Open the generated exception record and choose **Attach record to existing case**.
3. Enter the reference of a case in the local CCD database and submit.
4. Open that case. The PDF should appear under **Documents to be reviewed →
   Scanned Documents**. For this fix, use a case in **Awaiting information** and
   confirm its state stays the same after attachment.

`No journey classification supplied` means the exception record is missing
metadata required by the orchestrator. Use the record printed by the ingestion
helper above; an empty record created through XUI can save successfully but
cannot be attached. `No case found for reference` can also mean that the signed-in
user lacks access to the target case, even when it exists in the local database.

The exception-record schema is read from the pinned `bulk-scan-ccd-definitions`
submodule in `prl-ccd-definitions`, using its own spreadsheet template. Fields,
permissions and event layouts are preserved. Callback hosts and the upstream
`{NeverShowThisFieldOnUI}` placeholder are substituted; the latter resolves to
`DO_NOT_SHOW`, matching the deployed AAT conditions.
Generation writes an ignored spreadsheet under
`prl-ccd-definitions/build/exception-record/`. AAT and production generation are
unchanged. See [Exception records](exception-records.md).

The pinned orchestrator digest was checked against the running production
deployment on 4 December 2026:
`sha256:fe11a4b5df3b03170819111b6c30576d1de35dba0c57a09371dd43e073396a13`.
The four Private Law creation/update/envelope-search flags and CDAM setting also
match that deployment. Re-check these when production releases change.

This is parity for the envelope-to-record and document-attachment business
path, not the complete production infrastructure. The image's built-in local
JMS mode uses ActiveMQ instead of Azure Service Bus, so Azure delivery, retry
and dead-letter behaviour are not reproduced. The helper stands in for the
scanner/processor's envelope output; ZIP validation, virus scanning and OCR are
not exercised. Authentication and document storage use AAT. New-case/OCR
transformation and payment-processing services are not configured for this
PDF-only attachment test. Do not use this setup to claim those paths have been
tested.

The extra containers have memory limits of 768 MB for the orchestrator, 128 MB
for its database and 320 MB for the broker. The broker port is bound to localhost.
Earlier records created manually may still lack required scan metadata. Create
a fresh record through the queue rather than silently repairing their data.

For logs or to stop the extra containers explicitly:

```bash
./bin/cftlib/bulk-scan.sh logs
./gradlew stopBulkScan
```

Stopping preserves their database. Imported exception records also remain in
local CCD when switching back to the normal startup.

To re-import both definitions while this option is running:

```bash
PRL_BULK_SCAN_ENABLED=true ./bin/cftlib/import-ccd-definitions.sh
```

The same three import environment variables listed above are required.

## Reindex Elasticsearch

You will need the environment variables set as above.

```bash
./bin/cftlib/reindex-elasticsearch.sh
```
