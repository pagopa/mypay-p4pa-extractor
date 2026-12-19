# mypay-p4pa-extractor

This application belong to the **Migration Toolkit** project, which is intended to migrate data from **MyPay4** to  **Piattaforma Unitaria** product.

See [p4pa-doc](https://github.com/pagopa/p4pa-doc) for further documentation on Piattaforma Unitaria.

## 🧱 Role

Extract data from MyPay4, MyPivot, FESP and myDictionary sources producing ZIP files to import on Piattaforma Unitaria.

Supports **12 MigrationFileType**:

| # | MigrationFileType | Source | Format |
|---|---|---|---|
| 1 | `ORGANIZATIONS` | MyPay4 | CSV |
| 2 | `ORG_SIL_SERVICES` | MyPay4 | CSV |
| 3 | `DEBT_POSITIONS_TYPE` | MyPay4 | CSV |
| 4 | `DEBT_POSITIONS_TYPE_ORG` | MyPay4 + myDictionary | CSV (enriched) |
| 5 | `DEBT_POSITIONS_TYPE_ORG_OPERATORS` | MyPay4 | CSV |
| 6 | `DEBT_POSITIONS` | MyPay4 | CSV |
| 7 | `DEBT_POSITIONS_PAID` | MyPay4 | CSV |
| 8 | `PAYMENT_NOTIFICATION` | myPivot4 | CSV |
| 9 | `PAYMENTS_REPORTING_MYPAY` | FESP | XML (FdR) |
| 10 | `PAYMENTS_REPORTING_MYPIVOT` | myPivot4 *(optional)* | XML (FdR) |
| 11 | `TREASURY_CSV_COMPLETE` | myPivot4 *(optional)* | CSV (IUF only) |
| 12 | `ASSESSMENTS` | myPivot4 *(optional)* | CSV |
| 13 | `ASSESSMENTS_REGISTRY` | myPivot4 *(optional)* | CSV |

> myDictionary is invoked to populate fields in the `DEBT_POSITIONS_TYPE_ORG` record (`spontaneous_form_code` → `spontaneous_form_structure`).

## 🌐 APIs

See [OpenAPI](openapi/generated.openapi.json), exposed through the following path:
* `/swagger-ui/index.html`

### 📌 Relevant APIs

| Method | Path | Description |
|---|---|---|
| `POST` | `/extract` | Start an extraction for one `MigrationFileType` and one or more organizations |
| `GET` | `/extract/{id}` | Get the extraction status (`NEW`, `RUNNING`, `COMPLETED`, `FAILED`) |
| `GET` | `/extract/{id}/files` | List produced ZIP files by scanning the filesystem (`STORAGE_PATH/<id>/`) |

The status is persisted as `NEW` before the extraction task is submitted and the POST
returns `202 Accepted`. It becomes `RUNNING` when the task starts, then `COMPLETED`
or `FAILED`. A rejected task is marked as `FAILED` and the POST propagates the error
instead of accepting the extraction.



### 📌 Common HTTP status returned

* `202`: Extraction started successfully
* `200`: Successful operation
* `400`: Bad request (e.g. more than one fileType, missing required parameters)
* `401`: Unauthorized (invalid Basic Auth credentials)
* `404`: Extraction not found

## 🔎 Monitoring

See available actuator endpoints through the following path:
* `/actuator`

### 📌 Relevant endpoints

* Health (provide an accessToken to see details): `/actuator/health`
  * Liveness: `/actuator/health/liveness`
  * Readiness: `/actuator/health/readiness`
* Metrics: `/actuator/metrics`
  * Prometheus: `/actuator/prometheus`

Further endpoints are exposed through the JMX console.

## ✏️ Logging

See [log configured pattern](/src/main/resources/logback-spring.xml).

## 🔗 Dependencies

### 🗄️ Resources

* MyPay4 PostgreSQL database (read-only — types 1–7)
* FESP PostgreSQL database (read-only — type 9)
* myPivot4 PostgreSQL database (read-only — types 8, 10–12, **optional**, enabled via `MYPIVOT_ENABLED=true`)

### 🌍 External

* **myDictionary** — REST API to retrieve `spontaneous_form_structure` JSON for `DEBT_POSITIONS_TYPE_ORG` enrichment (`GET /mydictionary/get.html?codice=<spontaneous_form_code>`)

## 🔧 Configuration

See [application.yml](src/main/resources/application.yml) for each configurable property.

### 📌 Relevant configurations

#### 🌐 Application Server

| ENV | DESCRIPTION | DEFAULT |
|---|---|---|
| `SERVER_PORT` | Application server listening port | `8080` |

#### 🔐 Authentication

| ENV | DESCRIPTION | DEFAULT |
|---|---|---|
| `CLIENT_ID` | Username for HTTP Basic Auth on extractor APIs | — |
| `CLIENT_SECRET` | Password for HTTP Basic Auth on extractor APIs | — |

#### 📦 Storage

| ENV | DESCRIPTION | DEFAULT |
|---|---|---------|
| `STORAGE_PATH` | Base path where extracted ZIP files are written (`<STORAGE_PATH>/<extractionId>/<fileType>_<version>.zip`, with an optional `.cipher` suffix when encryption is enabled). A ZIP may contain either one `<export>.csv` entry or multiple split entries named `<export>_part_NNN.csv`. **Must be a shared folder accessible by multiple extraction instances (WRITE_MANY/READ_MANY)** to support concurrent operations and distributed deployments. Files returned by `/extract/{id}/files` API are unencrypted (in clear); encryption is optional (`FILE_ENCRYPT_ENABLED`), and it is the responsibility of the operator to ensure temporary file handling and cleanup of sensitive data. | `tmp`   |
| `TMP_FOLDER` | Absolute path towards temporary folder on file system | `/tmp`  |

#### 🗄️ MyPay4 Database

| ENV | DESCRIPTION | DEFAULT |
|---|---|---|
| `MP4_DB_HOST` | MyPay4 PostgreSQL host | — |
| `MP4_DB_PORT` | MyPay4 PostgreSQL port | `5432` |
| `MP4_DB_NAME` | MyPay4 database name | — |
| `MP4_DB_USER` | MyPay4 JDBC user (read-only) | — |
| `MP4_DB_PASSWORD` | MyPay4 JDBC password | — |

#### 🗄️ FESP Database

| ENV | DESCRIPTION | DEFAULT |
|---|---|---|
| `FESP_DB_HOST` | FESP PostgreSQL host | — |
| `FESP_DB_PORT` | FESP PostgreSQL port | `5432` |
| `FESP_DB_NAME` | FESP database name | — |
| `FESP_DB_USER` | FESP JDBC user (read-only) | — |
| `FESP_DB_PASSWORD` | FESP JDBC password | — |

#### 🗄️ myPivot4 Database *(optional)*

| ENV | DESCRIPTION                                                                                      | DEFAULT |
|---|--------------------------------------------------------------------------------------------------|---|
| `MPV4_DB_HOST` | myPivot4 PostgreSQL host *(required if `MYPIVOT_ENABLED=true`)*                                  | — |
| `MPV4_DB_PORT` | myPivot4 PostgreSQL port                                                                         | `5432` |
| `MPV4_DB_NAME` | myPivot4 database name *(required if `MYPIVOT_ENABLED=true`)*                                    | — |
| `MPV4_DB_USER` | myPivot4 JDBC user (read-only) *(required if `MYPIVOT_ENABLED=true`)*                            | — |
| `MPV4_DB_PASSWORD` | myPivot4 JDBC password *(required if `MYPIVOT_ENABLED=true`)*                                    | — |

#### ⚡ Async extraction

| ENV | DESCRIPTION | DEFAULT |
| --- | --- | --- |
| `ASYNC_CORE_POOL_SIZE` | Core thread pool size for async extractions | `2` |
| `ASYNC_MAX_POOL_SIZE` | Max thread pool size for async extractions | `5` |
| `ASYNC_QUEUE_CAPACITY` | Queue capacity for async extraction tasks | `10` |

#### 🌍 External services

| ENV | DESCRIPTION | DEFAULT |
|---|---|---|
| `MYDICTIONARY_BASE_URL` | myDictionary service base URL | — |
| `MYDICT_API_KEY` | myDictionary API key | — |

#### ✏️ Logging

| ENV | DESCRIPTION | DEFAULT |
|---|---|---|
| `LOG_LEVEL_ROOT` | Base level | `INFO` |
| `LOG_LEVEL_PAGOPA` | Base level of custom classes | `INFO` |
| `LOG_LEVEL_SPRING` | Level applied to Spring framework | `INFO` |
| `LOG_LEVEL_SPRING_BOOT_AVAILABILITY` | To print availability events | `DEBUG` |
| `LOGGING_LEVEL_API_REQUEST_EXCEPTION` | Level applied to APIs exception | `INFO` |
| `LOG_LEVEL_PERFORMANCE_LOG` | Level applied to [PerformanceLog](https://raw.githubusercontent.com/pagopa/p4pa-doc/refs/heads/main/reference/technical-docs/Logging.pdf) | `INFO` |
| `LOG_LEVEL_PERFORMANCE_LOG_API_REQUEST` | Level applied to [API Performance Log](https://raw.githubusercontent.com/pagopa/p4pa-doc/refs/heads/main/reference/technical-docs/Logging.pdf) | `INFO` |
| `LOG_LEVEL_PERFORMANCE_LOG_REST_INVOKE` | Level applied to [REST invoke Performance Log](https://raw.githubusercontent.com/pagopa/p4pa-doc/refs/heads/main/reference/technical-docs/Logging.pdf) | `INFO` |

#### 🔁 Integrations

##### 🔗 REST

| ENV | DESCRIPTION | DEFAULT |
|---|---|---|
| `DEFAULT_REST_CONNECTION_POOL_SIZE` | Default connection pool size | `10` |
| `DEFAULT_REST_CONNECTION_POOL_SIZE_PER_ROUTE` | Default connection pool size per route | `5` |
| `DEFAULT_REST_CONNECTION_POOL_TIME_TO_LIVE_MINUTES` | Default connection pool TTL (minutes) | `10` |
| `DEFAULT_REST_TIMEOUT_CONNECT_MILLIS` | Default connection timeout (milliseconds) | `120000` |
| `DEFAULT_REST_TIMEOUT_READ_MILLIS` | Default read timeout (milliseconds) | `120000` |

#### 💼 Business logic

| ENV | DESCRIPTION | DEFAULT |
|---|---|---|
| `STORAGE_PATH` | Base path for extracted ZIP files | `/data/extractions` |
| `MYPIVOT_ENABLED` | Enable myPivot4 extraction, including Payments Reporting. If `false`, adapters related to MyPivot are skipped | `false` |
| `BROKER_CF` | Fiscal code of the broker/intermediary running the extraction (used as context metadata) | — |
| `BROKER_IPA_CODE` | Optional IPA code of the broker/intermediary running the extraction | — |
| `GPD_ENABLED` | Enable the GPD-only filter for open debt positions. When `false`, open positions keep the legacy behavior; when `true`, only positions with a non-null `gpd_iupd` and status `S` are exported | `false` |
| `CSV_SEPARATOR_CHAR` | Separator character used when generating CSV files | `;` |
| `CSV_QUOTE_CHAR` | Quote character used when generating CSV files | `"` |
| `FILE_ENCRYPT_ENABLED` | Enable the encryption of the extracted files. **Files are returned unencrypted via the `/extract/{id}/files` API regardless of this setting.** When encryption is enabled, it is the responsibility of the operator to ensure secure temporary storage and cleanup of extracted data. | `false` |
| `MYPAY_PATH_DIRECTORY_ROOT_ENTI` | Value of `mypay.path.directoryRootEnti`: existing MyPay-share directory containing Payments Reporting XML files at `<directoryRootEnti>/<codice-IPA>/<de_nome_file_scaricato>`. | `TMP_FOLDER` |

`GPD_ENABLED` is bound from `extractor.export.gpd-enabled` in `application.yml` to
`ExtractorExportProperties.gpdEnabled`. The `DebtPositionDao` translates it into the
`skipGpdEnabledFilter` parameter of the open debt-position query.

##### MyPay properties

The following global properties are exported for configuration in the migrated MyPay environment.

| ENV | PROPERTY KEY | DESCRIPTION | DEFAULT |
|---|---|---|---|
| `MYPAY_PROP_NOTIFICA_IO_MARKDOWN` | `notificaIo.markdown` | IO notification markdown exported for `DEBT_POSITIONS_TYPE` |  |
| `MYPAY_PROP_NOTIFICA_IO_SUBJECT` | `notificaIo.subject` | IO notification subject exported for `DEBT_POSITIONS_TYPE` |  |

##### 📌 Entity file type configurations

| ENV                                                  | DESCRIPTION | DEFAULT |
|------------------------------------------------------|---|---|
| `EXPORT_PAGE_SIZE_ORGANIZATIONS`                     | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_ORG_SIL_SERVICES`                  | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_DEBT_POSITIONS_TYPE`               | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_DEBT_POSITIONS_TYPE_ORG`           | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_DEBT_POSITIONS_TYPE_ORG_OPERATORS` | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_DEBT_POSITIONS`                    | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_DEBT_POSITIONS_PAID`               | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_PAYMENT_NOTIFICATION`              | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_PAYMENTS_REPORTING_MYPAY`          | Maximum number of MyPay Payments Reporting flow identifiers processed in each ZIP part | `1000` |
| `EXPORT_PAGE_SIZE_PAYMENTS_REPORTING_MYPIVOT`        | Maximum number of MyPivot Payments Reporting flow identifiers processed in each ZIP part | `1000` |
| `EXPORT_PAGE_SIZE_TREASURY_CSV_COMPLETE`            | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_ASSESSMENTS`                       | Maximum number of records to write to an exported file before creating a new one | `1000` |
| `EXPORT_PAGE_SIZE_ASSESSMENTS_REGISTRY`             | Maximum number of records to write to an exported file before creating a new one | `1000` |

#### 🔑 Encryption keys

| ENV | DESCRIPTION | DEFAULT |
|---|---|---|
| `FILE_ENCRYPT_PSW` | Password used to encrypt produced files (used only if `FILE_ENCRYPT_ENABLED=true`). Ignored if encryption is disabled. | `` |

## Extraction queries customization

Extraction SQL queries are loaded from classpath resources under `/db/**` (see `SqlLoader`).  
To customize them, add to the classpath a resource with the same path as the query to override (for example via external application resources or additional classpath entries at startup).

### MyPay

| PU Entity                                    | Resource | Parameters | Description |
|----------------------------------------------| ------------------------- | ------------------------------------------------ | ----------------------------- |
| organization                                 | `/db/mypay/organization/organization.sql` | <li>ipaCodes: organization IPA codes (nullable list)<br><li>skipModifiedFromFilter: `true` to skip the modification lower-bound filter<br><li>modifiedFrom: extraction start date at 00:00 (nullable)<br><li>skipModifiedToExclusiveFilter: `true` to skip the modification upper-bound filter<br><li>modifiedToExclusive: extraction end date +1 day at 00:00 (nullable)<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | Organization entity extractor |
| org_sil_services (paid notification outcome) | `/db/mypay/org-sil-service/paid-notification-outcome.sql` | <li>skipCodIpaEnteFilter: `true` to skip the organization IPA-code filter<br><li>codIpaEnte: organization IPA code (nullable)<br><li>skipApplicationNameFilter: `true` to skip application-name filtering<br><li>applicationNames: application names to include<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | ORG_SIL_SERVICES extractor for `PAID_NOTIFICATION_OUTCOME` source (`mygov_ente_sil`) |
| org_sil_services (actualization)             | `/db/mypay/org-sil-service/actualization.sql` | <li>skipCodIpaEnteFilter: `true` to skip the organization IPA-code filter<br><li>codIpaEnte: organization IPA code (nullable)<br><li>skipApplicationNameFilter: `true` to skip application-name filtering<br><li>applicationNames: application names to include<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | ORG_SIL_SERVICES extractor for `ACTUALIZATION` source (`mygov_ente_tipo_dovuto`) |
| debt_positions_type                          | `/db/mypay/debt-position-type/debt-position-type.sql` | <li>brokerCf: intermediary fiscal code from `BROKER_CF` or `PA_IDENTIFICATIVO_INTERMEDIARIO_PA`<br><li>skipDebtPositionTypeCodesFilter: `true` when no debt position type code filter is provided<br><li>debtPositionTypeCodes: debt position type codes to include<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | Global full-load `DEBT_POSITIONS_TYPE` extractor. Reads `mygov_ente_tipo_dovuto` joined to `mygov_ente`, keeps the lowest `mygov_ente_tipo_dovuto_id` for each combination of `cod_tipo`, `cod_tassonomico`, and `cod_tipo_ente` using `ROW_NUMBER()`, and supports pagination. It does not support IPA, logical-key, or incremental filters. |
| debt_positions_type_org                      | `/db/mypay/debt-position-type-org/debt-position-type-org.sql` | <li>ipaCode: organization IPA code<br><li>skipDebtPositionTypeOrgCodesFilter: `true` when no debt position type org code filter is provided<br><li>debtPositionTypeOrgCodes: debt position type org codes to include<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | `DEBT_POSITIONS_TYPE_ORG` extractor scoped to one organization. Reads `mygov_ente_tipo_dovuto` joined to `mygov_ente` and supports logical-key and pagination filters. |
| debt_positions_type_org_operators            | `/db/mypay/debt-positions-type-org-operators/debt-positions-type-org-operators.sql` | <li>ipaCode: organization IPA code<br><li>skipDPTOrgCode2operatorFCPairsFilter: `true` when neither standalone type codes nor pairs are provided<br><li>standaloneDebtPositionTypeOrgCodes: type codes matching any operator<br><li>DPTypeOrgCode2operatorFCPairs: paired `(debtPositionTypeOrgCode, operatorFiscalCode)` values from the request filter<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0) | `DEBT_POSITIONS_TYPE_ORG_OPERATORS` extractor scoped to one organization. Reads MyPay operator associations for debt position types and supports optional standalone type codes and paired code/operator filters with pagination. |
| debt_positions (open/updated)                | `/db/mypay/debt-positions/debt-positions-open.sql` | <li>codIpaEnte: organization IPA code (required)<br><li>skipCodIudFilter: `true` to skip the `iuds` filter<br><li>iuds: debt position IUD filter on `mygov_dovuto.cod_iud` (nullable list)<br><li>skipDateFromFilter: `true` to skip the `dateFrom` filter<br><li>dateFrom: extraction start date at 00:00 applied to `mygov_dovuto.dt_ultima_modifica` (nullable)<br><li>skipDateToExclusiveFilter: `true` to skip the `dateToExclusive` filter<br><li>dateToExclusive: extraction end date +1 day at 00:00 applied to `mygov_dovuto.dt_ultima_modifica` (nullable)<br><li>skipGpdEnabledFilter: `true` to skip the GPD-only filter<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | `DEBT_POSITIONS` extractor for open or modified debt positions from `mygov_dovuto`, joined to `mygov_flusso` and `mygov_ente`. Transfer 1 is built from the main payment entity and uses the IBAN configured for its debt-position type, falling back to the organization IBAN; when present, the multibeneficiary record is exported as transfer 2. The GPD-only condition is enabled by `GPD_ENABLED=true` and selects records with a non-null `gpd_iupd` and status `S`; otherwise the legacy filter is skipped. |
| debt_positions (cancelled)                   | `/db/mypay/debt-positions/debt-positions-cancelled.sql` | <li>codIpaEnte: organization IPA code (required)<br><li>skipCodIudFilter: `true` to skip the `iuds` filter<br><li>iuds: debt position IUD filter on `mygov_dovuto_elaborato.cod_iud` (nullable list)<br><li>skipDateFromFilter: `true` to skip the `dateFrom` filter<br><li>dateFrom: extraction start date at 00:00 applied to `mygov_dovuto_elaborato.dt_creazione` (nullable)<br><li>skipDateToExclusiveFilter: `true` to skip the `dateToExclusive` filter<br><li>dateToExclusive: extraction end date +1 day at 00:00 applied to `mygov_dovuto_elaborato.dt_creazione` (nullable)<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | `DEBT_POSITIONS` extractor for cancelled debt positions from `mygov_dovuto_elaborato`, joined to `mygov_flusso`, `mygov_ente`, and `mygov_anagrafica_stato`, constrained to `ANNULLATO` status and filtered by IUD and creation date interval. |
| debt_positions_paid                          | `/db/mypay/debt-positions-paid/debt-positions-paid.sql` | <li>codIpaEnte: organization IPA code (required)<br><li>iuvs: IUV filter on `mygov_dovuto_elaborato.cod_rp_silinviarp_id_univoco_versamento` (nullable list)<br><li>skipIuvsFilter: `true` to skip the `iuvs` filter<br><li>createdFrom: extraction start timestamp applied to `mygov_dovuto_elaborato.dt_creazione` (nullable)<br><li>skipCreatedFromFilter: `true` to skip the `createdFrom` filter<br><li>createdTo: extraction end timestamp applied to `mygov_dovuto_elaborato.dt_creazione` (nullable)<br><li>skipCreatedToFilter: `true` to skip the `createdTo` filter<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | `DEBT_POSITIONS_PAID` extractor for completed debt positions from `mygov_dovuto_elaborato`, joined to `mygov_flusso`, `mygov_ente`, `mygov_anagrafica_stato`, and `mygov_receipt`, with an optional IUV filter and creation date interval. |
For `DEBT_POSITIONS_TYPE_ORG_OPERATORS` and `TREASURY_CSV_COMPLETE`, logical-key filters must contain either only first components or only complete pairs, never a mixture. Use `TARI,TASI` or `TARI|CF1,TASI|CF2` for operators, and `2025,2026` or `2025|A,2026|B` for treasury. An omitted or null logical key applies no key filter; empty strings and incomplete pairs are invalid.
For `DEBT_POSITIONS`, `filters.logicalKey` accepts comma-separated IUD values, not IUV values. The IUD filter applies to both open and cancelled positions; `DEBT_POSITIONS_PAID` continues to use IUV values.

### FESP

| PU Entity | Resource | Parameters | Description |
|---|---|---|---|
| payments_reporting | `/db/fesp/payments-reporting/payments-reporting.sql` | <li>ipaCode: organization IPA code (required)<br><li>dateFrom: inclusive modification timestamp lower bound (nullable)<br><li>skipDateFromFilter: `true` to skip the `dateFrom` filter<br><li>dateTo: inclusive modification timestamp upper bound (nullable)<br><li>skipDateToFilter: `true` to skip the `dateTo` filter<br><li>skipFlowIdentifiersFilter: `true` to skip the flow identifier filter<br><li>flowIdentifiers: flow identifiers to include (nullable list, and combinable with date filters)<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | Retrieves XML reporting files with status `OK` from FESP. |


### MyPivot

| PU Entity                     | Resource | Parameters | Description |
| ------------ | ------------------------- | ------------------------------------------------ | ----------------------------- |
| payments_reporting (flow list) | `/db/mypivot/payments-reporting/payments-reporting-flow.sql` | <li>ipaCode: organization IPA code (required)<br><li>createdFrom: creation timestamp lower bound (nullable, resolved from `lastExtractionDate` when `dateFrom` is absent)<br><li>skipCreatedFromFilter: `true` to skip the creation lower-bound filter<br><li>createdTo: creation timestamp upper bound (nullable)<br><li>skipCreatedToFilter: `true` to skip the creation upper-bound filter<br><li>flowIdentifiers: flow identifiers from the optional logical key<br><li>skipFlowIdentifiersFilter: `true` to skip the flow identifier filter<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0) | Selects stable, paginated flow identifiers from `mygov_flusso_rendicontazione` joined to `mygov_ente`. |
| payments_reporting (flow rows) | `/db/mypivot/payments-reporting/payments-reporting-flow-rows.sql` | <li>ipaCode: organization IPA code (required)<br><li>flowIdentifiers: selected flow identifier<br><li>createdFrom: creation timestamp lower bound (nullable)<br><li>skipCreatedFromFilter: `true` to skip the creation lower-bound filter<br><li>createdTo: creation timestamp upper bound (nullable)<br><li>skipCreatedToFilter: `true` to skip the creation upper-bound filter | Retrieves the payment-detail rows for a selected flow with the same organization and creation-date filters as the flow-list query. |
| organization (treasury check) | `/db/mypivot/organization/has-treasury.sql` | <li>codIpaEnte: organization IPA code | Check if treasury extraction is enabled for organization |
| debt_positions_type_org       | `/db/mypivot/debt-position-type-org/is-external.sql` | <li>ipaCode: organization IPA code<br><li>debtPositionsTypeOrgCode: debt position type logical key | Check if `DEBT_POSITIONS_TYPE_ORG` is external for the organization and logical key. |
| payment_notification          | `/db/mypivot/payment-notification/payment-notification.sql` | <li>ipaCode: organization IPA code (required)<br><li>skipIudFilter: `true` when no IUD filter is provided<br><li>iuds: IUD values from the request filter<br><li>skipCreatedFromFilter: `true` to skip the creation lower-bound filter<br><li>createdFrom: creation timestamp lower bound (nullable)<br><li>skipCreatedToFilter: `true` to skip the creation upper-bound filter<br><li>createdTo: creation timestamp upper bound (nullable)<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | `PAYMENT_NOTIFICATION` extractor from MyPivot. |
| treasury_csv_complete         | `/db/mypivot/treasury-csv-complete/treasury-csv-complete.sql` | <li>ipaCode: organization IPA code (required, resolved one at a time from the request ipaCodes)<br><li>skipYear2codeBollettaPairsFilter: `true` when neither standalone years nor bill pairs are provided<br><li>billYears: standalone bill years matching any bill code<br><li>year2codeBollettaPairs: paired `(annoBolletta, codBolletta)` values from the request filter<br><li>skipUpdatedFromFilter: `true` to skip the modification lower-bound filter<br><li>updatedFrom: modification timestamp lower bound (nullable)<br><li>skipUpdatedToFilter: `true` to skip the modification upper-bound filter<br><li>updatedTo: modification timestamp upper bound (nullable)<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0) | `TREASURY_CSV_COMPLETE` extractor for treasury flows. |
| assessments                   | `/db/mypivot/assessments/assessments-export.sql` | <li>ipaCode: organization IPA code<br><li>assessmentCodes: assessment names to include (nullable list)<br><li>skipAssessmentCodesFilter: `true` to skip the `assessmentCodes` filter<br><li>dateFrom: extraction start timestamp (nullable)<br><li>skipDateFromFilter: `true` to skip the `dateFrom` filter<br><li>dateTo: extraction end timestamp (nullable)<br><li>skipDateToFilter: `true` to skip the `dateTo` filter<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0, nullable) | `ASSESSMENTS` extractor from `mygov_accertamento` joined to `mygov_accertamento_dettaglio`. When no `dateFrom` is supplied, the DAO uses `lastExtractionDate` as its lower bound; if both are supplied, they must match. Results are paginated with `LIMIT/OFFSET`. |
| assessments_registry         | `/db/mypivot/assessments-registry/assessments-registry-export.sql` | <li>ipaCode: organization IPA code<br><li>debtPositionTypeOrgCodes: debt position type organization codes to include (nullable list)<br><li>skipDebtPositionTypeOrgCodesFilter: `true` to skip the `debtPositionTypeOrgCodes` filter<br><li>dateFrom: extraction start timestamp (nullable)<br><li>skipDateFromFilter: `true` to skip the `dateFrom` filter<br><li>dateTo: extraction end timestamp (nullable)<br><li>skipDateToFilter: `true` to skip the `dateTo` filter<br><li>limit: page size (> 0)<br><li>offset: page start (>= 0) | `ASSESSMENTS_REGISTRY` extractor from `mygov_anagrafica_uff_cap_acc` joined to `mygov_ente`. When no `dateFrom` is supplied, the DAO uses `lastExtractionDate` as its lower bound; if both are supplied, they must match. It is paginated with `LIMIT/OFFSET`. |

## 🛠️ Getting Started

### 📝 Prerequisites

Ensure the following tools are installed on your machine:

1. **Java 21+**
2. **Gradle** (or use the Gradle wrapper included in the repository)
3. **Docker** (to build and run on an isolated environment, optional)

Access to the following databases is required:
- MyPay4 PostgreSQL (read-only)
- FESP PostgreSQL (read-only)
- myPivot4 PostgreSQL (read-only, optional — set `MYPIVOT_ENABLED=true`)

### 🔐 Write Locks

```sh
./gradlew dependencies --write-locks
```

### ❇️ Check for updates

```sh
./gradlew dependencyUpdates
```

### ⚙️ Build

```sh
./gradlew clean build
```

### 🧪 Test

#### 📌 JUnit

```sh
./gradlew test
```

### 🚀 Run local

```sh
./gradlew bootRun
```

### 🐳 Build & run through Docker

```sh
docker build -t mypay-p4pa-extractor .
docker run --env-file <ENV_FILE> mypay-p4pa-extractor
```


### ⚖️ Generate dependencies licenses

```sh
./gradlew generateLicenseReport
```
