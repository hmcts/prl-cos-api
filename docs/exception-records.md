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
