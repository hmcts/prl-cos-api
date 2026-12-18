# Exception records

The optional bulk-scan setup enables exception records in local and preview
environments. An exception record (`PRIVATELAW_ExceptionRecord`) holds scanned
documents that can be attached to an existing Private Law case (`PRLAPPS`).

## Local setup

Run this instead of the normal `bootWithCCD` launcher:

```bash
./gradlew bootWithCCDBulkScan
```

It starts CFTLib plus bulk-scan-orchestrator on port 8582, its database and
ActiveMQ. XUI's WA task checks are disabled for this launcher, so no separate
WA checkout or Camunda setup is needed. Attachment callbacks and case access
checks still run; WA task creation and completion are outside this setup.
The launcher sets `PRL_BULK_SCAN_ENABLED=true`, enabling generation
and import of both the main Private Law and Exception Record definitions.
Credentials are loaded automatically from the `bulk-scan-aat` Key Vault.

See [CFTLib](cftlib.md#optional-bulk-scan-attachment-journey) for prerequisites
and usage.

### Create a local test record and attach it

Run the commands from the `prl-cos-api` directory, with Docker and the VPN
running, Azure registry login completed, and `node` and `az` available on your
PATH. The startup above loads the service credentials automatically; the helper
does not need your test user's email or password as arguments.

1. Start `./gradlew bootWithCCDBulkScan` in one terminal, or through IntelliJ,
   and leave it running until the services are ready.
2. Create or choose a C100 or FL401 case in local XUI at
   `http://localhost:3000`. Note its case number. For the Awaiting information
   fix, use a case in that state.
3. In a second terminal, create an exception record containing a test PDF:

   ```bash
   node bin/cftlib/create-exception-record.mjs "/absolute/path/to/test.pdf"
   ```

   Replace the path with an existing PDF. The helper uploads it through local
   CDAM and queues a scan envelope for the local orchestrator. It prints the
   new exception record's reference and an XUI link when the record is found.
4. Open the printed link and sign in with the bulk-scan test user. That user
   needs access to both the exception record and the target PRL case, including
   permission to run `attachScannedDocs`.
5. Select **Attach record to existing case** from **Next step**, enter the
   target C100/FL401 case number from step 2, and submit. The target case number
   is different from the exception record's reference printed by the helper.
6. Open the target case and check **Documents to be reviewed → Scanned
   Documents**. Confirm the PDF opens and the case state has not changed.
   The exception record should now show **Attached to case**.

The helper creates the exception record; attachment is completed through XUI.
It uses local service URLs and is intended for CFTLib, rather than preview or
AAT. If it cannot find the record within its polling timeout, check:

```bash
./bin/cftlib/bulk-scan.sh logs
```

## Preview attachment setup

Add **`pr-values:bulk-scan`** to the CCD definitions PR and rebuild to deploy
the orchestrator and enable **Attach record to existing case**. It can be
combined with **`pr-values:wa`**; Work Allocation is optional.

The orchestrator uses the PR's CCD, CDAM and a separate PR database. Jenkins
supplies credentials from `bulk-scan-aat` through a release-specific Kubernetes
Secret. Authentication and underlying document storage use AAT. Queue polling
is disabled in preview.

## Definition generation and import

`prl-ccd-definitions` generates the Exception Record workbook from its pinned
`bulk-scan-ccd-definitions` submodule using
`bin/generate-exception-record-definition.js`. The generator substitutes the
orchestrator callback URL and excludes **Complete DCN processing**.

Generated files are stored under `build/exception-record/` in that repository.
Local startup copies both workbooks into this repository's
`build/definitionsToBeImported/` for `CftLibConfig` to import. Preview's
`HighLevelDataSetupApp` imports both directly from CCD definitions, with the
main workbook first. Without an orchestrator URL, the generated definition
omits the attachment event.

## Attachment flow and access

**Attach record to existing case** calls the orchestrator's
`/callback/attach_case` endpoint. It triggers `attachScannedDocs` on the target
case, which invokes COS at `/attach-scan-docs/about-to-submit`.

Bulk-scan roles grant access to exception records. The user must also have
permission to access the target Private Law case and run `attachScannedDocs`.
