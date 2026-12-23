# mock-payment-schema

A Spring Boot service on port 8080 with exactly two jobs:

- **e2e test tooling.** Its Zeebe workers (`mockInitiateTransfer`, `getMockStatus` and the other `mock*` jobs) stand
  in for a payment scheme in the mock flows, so they complete without one. `mockFailure.percentage` makes a chosen
  share of them fail (0 never, 100 always), and `mockFailure.seed` repeats the sequence of draws (PHEE-436). It also
  receives batch callbacks at `GET/POST /batches/{batchId}/callback`, which the e2e suite reads back (PHEE-545).
- **A stand-in for the payer bank's batch authorization.** `POST /batches/{batchId}?command=authorize` is GovStack's
  getAuthorization(). It approves any batch below `threshold.amount` and declines the rest, **whatever the payer's
  balance**: it is not a funds check. For a real one, point bulk-processor's authorizer at connector-ams-mifosx,
  which checks the payer's Fineract account (PHEE-493).

It has no batch summary or detail endpoints (removed by PHEE-413): batch status comes from Payment Hub itself
(`/api/v1/batch`, `/api/v1/batch/detail`). Mifos Gazelle deploys it, as `paymenthub-ee-connector-mock-payment-schema`,
but doesn't ask it to authorize batches.

This is a module of [paymenthub-ee-e2e-tests](../README.md), so run every command from the
**repository root** with the module prefix.

## Build

```shell
./gradlew :mock-payment-schema:bootJar
```

The jar comes out as `build/libs/app.jar`. The image is built with the repository root as the build
context, because the `COPY` path in the Dockerfile is module-qualified:

```shell
docker build -f mock-payment-schema/Dockerfile -t paymenthub-ee-mock-payment-schema .
```

## Checkstyle
Use below command to execute the checkstyle test.
```shell
./gradlew :mock-payment-schema:checkstyleMain
```

## Spotless
Use below command to execute the spotless apply.
```shell
./gradlew :mock-payment-schema:spotlessApply
```

## BPMN flows (test tooling)

`bpmn/` holds the two flows that `mockFlowTest.feature` drives through this module's
demo-scheme workers:

- `minimal_mock_fund_transfer-DFSPID.bpmn` (MFT-001);
- `minimal_mock_fund_transfer_account_lookup-DFSPID.bpmn` (the account-lookup scenario;
  its `accountLookup` and `accountLookupCallback` jobs come from paymenthub-ee-bulk-processor,
  and identity-account-mapper answers the lookup with the `account-lookup` message).

They are test tooling for the Cucumber suite, and the lite edition (mifos-gazelle
`src/deployer/lite/`) deploys the MFT-001 flow. Gazelle does not deploy them (GAZ-392, PHEE-436).
Both are restored unchanged from mifos-gazelle commit `8fbf2f8~1`, where they lived in
`orchestration/feel/`. zeebe-ops takes a `-DFSPID` file's process id from its file name, so they
deploy as `minimal_mock_fund_transfer-<tenant>` and `minimal_mock_fund_transfer_account_lookup-<tenant>`.
Both files declare the same id inside (`minimal_mock_fund_transfer`): a tool that deploys them
unchanged, such as zbctl or the Modeler, turns the second into a new version of the first.
