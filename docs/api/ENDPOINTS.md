# Bahmni Core 1.2.0: REST endpoints

Generated from the controllers, REST resources and search handlers in this repo (including the uncommitted MPI/HIE work on `port-4628650-on-1.2.0`).
An importable Postman collection with every request below is in [`bahmni-core.postman_collection.json`](bahmni-core.postman_collection.json).

## Base URL and auth

Controllers map to `/rest/v1/...` under the OpenMRS web-services servlet, so the full URL is:

```
https://<host>/openmrs/ws/rest/v1/<path>
```

Every call needs an authenticated OpenMRS user. Use **Basic auth** (Postman: Authorization, Basic Auth) or call `GET /session` once with Basic auth and let Postman reuse the `JSESSIONID` cookie.

Paths in the tables are relative to `{{baseUrl}}` = `https://localhost/openmrs/ws/rest/v1`.


## Auth

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `session` |  | Login / get session (OpenMRS core). Returns sessionId and user. Uses Basic auth; Postman then keeps the JSESSIONID cookie. Not part of bahmni-core, but you need it first. |
| GET | `bahmnicore/whoami` |  | Who am I (privileges). Lists the logged-in user's privileges. |

## Encounters

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `bahmnicore/bahmniencounter/{{encounterUuid}}` | `includeAll` | Get encounter transaction |
| POST | `bahmnicore/bahmniencounter/find` | JSON body | Find encounter transaction. Body: BahmniEncounterSearchParameters. |
| POST | `bahmnicore/bahmniencounter` | JSON body | Create / update encounter transaction. Body: BahmniEncounterTransaction. Include `encounterUuid` to update an existing encounter. |
| DELETE | `bahmnicore/bahmniencounter/{{encounterUuid}}` | `reason` | Delete (void) encounter |
| POST | `bahmnicore/bahmniencountermodifier` | JSON body | Encounter modifier (run groovy modifier). Body: EncounterModifierData. Needs a matching groovy script under the Bahmni config encounterModifier folder. |
| POST | `bahmnicore/discharge` | JSON body | Discharge patient. Body: BahmniEncounterTransaction with a disposition. Also closes the IPD bed assignment. |
| GET | `encounter/{{encounterUuid}}` | `v` | Encounter (OpenMRS resource, Bahmni override). Standard OpenMRS encounter resource with a Bahmni `provider` property. |

## Visits

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `bahmnicore/visit/summary` | `visitUuid` | Visit summary |
| POST | `bahmnicore/visit/endVisit` | `visitUuid` | End visit. No body; visitUuid is a query param. |
| POST | `bahmnicore/visit/endVisitAndCreateEncounter` | `visitUuid`, JSON body | End visit and create encounter |
| GET | `bahmnicore/visitLocation/{{locationUuid}}` |  | Visit location for login location |
| GET | `bahmnicore/facilityLocation/{{locationUuid}}` |  | Facility location for location |

## Patients

| Method | Path | Params / body | Notes |
|---|---|---|---|
| POST | `bahmnicore/patientprofile` | JSON body | Create patient profile. Omit `identifier` to auto-generate from the identifier source. If you send an identifier ahead of the sequence you get 412 with the jump size; resend with header `Jump-Accepted: true`. |
| POST | `bahmnicore/patientprofile/{{patientUuid}}` | JSON body | Update patient profile |
| GET | `patientImage` | `patientUuid` | Patient image. Returns image/jpeg bytes. |
| GET | `bahmnicore/patientcontext` | `patientUuid`, `programUuid`, `personAttributes`, `programAttributes`, `patientIdentifiers` | Patient context (dashboard header). List params can be repeated. |
| GET | `bahmnicore/search/personname` | `q`, `key` | Person name autocomplete. key: givenName / middleName / familyName. |
| GET | `bahmnicore/search/personattribute` | `q`, `key` | Person attribute autocomplete. key = person attribute type name. |
| GET | `personattributetype` | `v` | Person attribute type (with concept) |
| POST | `patient/{{patientUuid}}/send/email` | JSON body | Send prescription email. Body: BahmniMailContent (extends MailContent from the communication module; field names depend on that module version). Requires SMTP configured. |

## MPI & HIE

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `bahmnicore/search/mpipatient` | `q`, `gender`, `nationalId`, `addressFieldValue`, `startIndex`, `loginLocationUuid` | MPI fuzzy patient search. `q` is required (a missing q throws a NullPointerException). Calls registrationcore.findFastSimilarOMRSPatients reflectively, so the eRegister registrationcore module must be installed. |
| GET | `bahmnicore/search/mpipatient/exact` | `identifier`, `q`, `loginLocationUuid` | MPI exact search by identifier. Identifiers containing `B1011` use the remote identifier type; all others use the local one. |
| POST | `bahmnicore/search/mpipatient` | `patientEcid` | Import patient from MPI |
| GET | `bahmnicore/sharedhealthrecord` | `patientIdentifier`, `fromDate`, `toDate`, `startIndex` | Search shared health records (XDS). `startIndex` is required (Integer.parseInt on a missing value gives a 500). Dates are yyyy-MM-dd. |
| POST | `bahmnicore/sharedhealthrecord` | `documentId` | Retrieve and import CDA document. Fetches the document from the HIE and creates a visit, encounter and vitals obs. |

## Observations

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `bahmnicore/observations` | `patientUuid`, `concept`, `scope`, `numberOfVisits`, `locale`, `filterObsWithOrders` | Obs by patient + concept. scope: latest / initial / (empty = all). Repeat `concept` for several. |
| GET | `bahmnicore/observations` | `visitUuid`, `concept`, `scope` | Obs by visit |
| GET | `bahmnicore/observations` | `encounterUuid`, `concept` | Obs by encounter |
| GET | `bahmnicore/observations` | `patientProgramUuid`, `concept`, `scope` | Obs by patient program |
| GET | `bahmnicore/observations` | `observationUuid`, `revision` | Single obs (optionally revision) |
| GET | `bahmnicore/observations/flowSheet` | `patientUuid`, `conceptSet`, `groupByConcept`, `conceptNames`, `numberOfVisits`, `initialCount`, `latestCount`, `startDate`, `endDate`, `enrollment`, `name` | Flowsheet (pivot table). groupByConcept is required. |
| GET | `bahmnicore/obsrelationships` | `targetObsUuid` | Obs relationships |
| GET | `bahmnicore/bahmniobs` | `patientUUID` | Trends: person obs. Note the upper-case UUID in the param name. |
| GET | `bahmnicore/bahmniobs/concepts` | `patientUUID` | Trends: concepts for patient |
| GET | `obs` | `s`, `patient`, `numberOfVisits`, `conceptNames`, `patientProgramUuid`, `v` | Visit forms search handler |
| GET | `bahmnicore/diseaseSummaryData` | `patientUuid`, `numberOfVisits`, `obsConcepts`, `drugConcepts`, `labConcepts`, `groupBy`, `initialCount`, `latestCount`, `startDate`, `endDate`, `visit` | Disease summary data. groupBy: visits / encounters. |
| POST | `bahmnicore/diseaseTemplates` | JSON body | Disease templates (all) |
| POST | `bahmnicore/diseaseTemplate` | JSON body | Disease template (single) |
| GET | `bahmnicore/patient/{{patientUuid}}/forms` | `formType`, `numberOfVisits`, `visitUuid`, `patientProgramUuid` | Form details for patient |

## Diagnosis & Disposition

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `bahmnicore/diagnosis/search` | `patientUuid`, `fromDate`, `visitUuid` | Search diagnoses |
| GET | `bahmnicore/diagnosis/delete` | `obsUuid` | Delete diagnosis (GET!). Destructive despite being a GET. |
| GET | `bahmnicore/disposition/visit` | `visitUuid` | Dispositions by visit |
| GET | `bahmnicore/disposition/visitWithLocale` | `visitUuid`, `locale` | Dispositions by visit with locale |
| GET | `bahmnicore/disposition/patient` | `patientUuid`, `numberOfVisits` | Dispositions by patient |
| GET | `bahmnicore/disposition/patientWithLocale` | `patientUuid`, `numberOfVisits`, `locale` | Dispositions by patient with locale |

## Orders & Drugs

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `bahmnicore/orders` | `patientUuid`, `orderTypeUuid`, `concept`, `visitUuid`, `orderUuid`, `numberOfVisits`, `includeObs`, `obsIgnoreList`, `locationUuids` | Orders for patient |
| GET | `order` | `s`, `patientUuid`, `orderTypeUuid` | Orders by order type (search handler) |
| GET | `bahmnicore/labOrderResults` | `patientUuid`, `numberOfVisits`, `numberOfAccessions` | Lab order results for patient |
| GET | `bahmnicore/labOrderResults` | `visitUuids` | Lab order results for visits |
| GET | `bahmnicore/drugOrders` | `patientUuid`, `includeActiveVisit`, `numberOfVisits`, `startDate`, `endDate` | Prescribed drug orders |
| GET | `bahmnicore/drugOrders/active` | `patientUuid`, `startDate`, `endDate` | Active drug orders |
| GET | `bahmnicore/drugOrders/prescribedAndActive` | `patientUuid`, `numberOfVisits`, `getOtherActive`, `visitUuids`, `getEffectiveOrdersOnly`, `startDate`, `endDate` | Prescribed and other active |
| GET | `bahmnicore/drugOrders/drugOrderDetails` | `patientUuid`, `isActive`, `includeConceptSet`, `excludeConceptSet`, `patientProgramUuid` | Drug order details |
| GET | `bahmnicore/drugOrders/{{orderUuid}}` |  | Drug order by order id |
| GET | `bahmnicore/drugOGram/regimen` | `patientUuid`, `patientProgramUuid`, `drugs` | Drug-O-Gram regimen |
| GET | `bahmnicore/calculateDose` | `dosageRequest` | Calculate dose. dosageRequest is a JSON string (Postman URL-encodes it). dosingRule: mg/kg / mg/m2. |
| GET | `drug` | `s`, `q`, `conceptUuid` | Drug search (ordered) |
| GET | `drug` | `s`, `q`, `searchTerm` | Drug search by concept set |
| GET | `order/{{orderUuid}}` | `v` | Order (OpenMRS resource, Bahmni override) |
| GET | `bahmniorderset` | `v` | Order sets: list |
| GET | `bahmniorderset` | `s`, `q`, `v` | Order sets: search |
| POST | `bahmniorderset` | JSON body | Order sets: create |
| GET | `bahmniorderset/{{orderSetUuid}}/bahmniordersetmember` |  | Order set members |
| DELETE | `bahmniorderset/{{orderSetUuid}}` |  | Order sets: delete |
| GET | `specimen` | `s`, `patientProgramUuid` | Specimens by patient program. Requires the bacteriology module. |

## Concepts

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `concept/{{conceptUuid}}` | `v` | Concept by uuid or name. Bahmni override: the path segment may be a concept name as well as a uuid. |
| GET | `concept` | `s`, `name`, `locale`, `v` | Concept by fully specified name |
| GET | `concept` | `s`, `name`, `dataTypes`, `locale` | Concepts by data type |
| GET | `bahmniconceptanswer` | `s`, `question`, `q` | Concept answers by question |
| GET | `bahmni/terminologies/concepts` | `term`, `limit`, `locale` | Terminology service concept search. Needs a TsConceptSearchService (e.g. SNOMED terminology module). |
| GET | `entitymapping` | `s`, `mappingType`, `entityUuid` | Entity mapping by type |
| GET | `entitymapping/{{entityUuid}}` |  | Entity mapping by entity uuid |

## Programs

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `bahmniprogramenrollment` | `patient`, `v` | Program enrollments for patient |
| GET | `bahmniprogramenrollment/{{patientProgramUuid}}` | `v` | Program enrollment by uuid |
| POST | `bahmniprogramenrollment` | JSON body | Enroll patient in program |
| POST | `bahmniprogramenrollment/{{patientProgramUuid}}` | JSON body | Update program enrollment |
| DELETE | `bahmniprogramenrollment/{{patientProgramUuid}}` | `purge` | Delete program enrollment |

## Documents & Notes

| Method | Path | Params / body | Notes |
|---|---|---|---|
| POST | `bahmnicore/visitDocument` | JSON body | Save visit documents. `image` is the relative path returned by uploadDocument. |
| POST | `bahmnicore/visitDocument/uploadDocument` | JSON body | Upload document file. content is base64 without the data: prefix. Returns {url}. 413 if larger than env DOCUMENT_MAX_SIZE_MB. |
| DELETE | `bahmnicore/visitDocument` | `filename` | Delete document file. Requires the Delete Patient Document privilege. |
| GET | `notes` | `noteStartDate`, `noteEndDate`, `noteType` | Get notes. Dates are UTC ISO strings. Without noteEndDate returns the single note for that date. |
| POST | `notes` | JSON body | Create notes. Body is an array. |
| POST | `notes/{{noteId}}` | JSON body | Update note |
| DELETE | `notes/{{noteId}}` | `reason` | Delete note |

## Config & Admin

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `bahmnicore/config` | `appName`, `configName` | Get config (by query) |
| GET | `bahmnicore/config/clinical/app.json` |  | Get config content (by path) |
| GET | `bahmnicore/config/all` | `appName` | All configs for app |
| GET | `bahmnicore/config/allApps` |  | All config app names |
| POST | `bahmnicore/config` | JSON body | Create config |
| PUT | `bahmnicore/config` | JSON body | Update config |
| GET | `bahmnicore/config/patient` |  | Patient config |
| GET | `bahmnicore/config/drugOrders` |  | Drug order config |
| GET | `bahmnicore/config/bahmniencounter` | `callerContext` | Encounter config |
| GET | `bahmnicore/sql` | `q`, `location_uuid`, `v` | SQL search (named query). `q` is the name of a global property holding the SQL; extra query params become SQL parameters. |
| GET | `bahmnicore/sql/globalproperty` | `property` | Global property value |
| GET | `bahmnicore/globalProperty/passwordPolicyProperties` |  | Password policy properties |
| GET | `bahmnicore/scheduledTasks` |  | Scheduled tasks status |
| GET | `addressHierarchy/{{addressEntryUuid}}` |  | Address hierarchy entry |
| GET | `addressHierarchy` | `uuids` | Address hierarchy entries (many) |
| GET | `provider` | `s`, `attributeName`, `attributeValue`, `q`, `includeAll` | Provider by attribute |
| GET | `bahmnicore/admin/export/conceptset` | `conceptName` | Export concept set (CSV zip) |
| GET | `bahmnicore/admin/upload/status` | `numberOfDays` | Import status |

## CSV Uploads

| Method | Path | Params / body | Notes |
|---|---|---|---|
| POST | `bahmnicore/admin/upload/patient` | multipart `file` | Upload patient CSV. multipart/form-data with a CSV in `file`. |
| POST | `bahmnicore/admin/upload/encounter` | `patientMatchingAlgorithm`, multipart `file` | Upload encounter CSV. multipart/form-data with a CSV in `file`. Needs the `bahmni.user.location` cookie (URL-encoded JSON {name,uuid}). |
| POST | `bahmnicore/admin/upload/form2encounter` | `patientMatchingAlgorithm`, multipart `file` | Upload form2encounter CSV. multipart/form-data with a CSV in `file`. Needs the `bahmni.user.location` cookie (URL-encoded JSON {name,uuid}). |
| POST | `bahmnicore/admin/upload/referenceterms` | multipart `file` | Upload referenceterms CSV. multipart/form-data with a CSV in `file`. |
| POST | `bahmnicore/admin/upload/referenceterms/new` | multipart `file` | Upload referenceterms/new CSV. multipart/form-data with a CSV in `file`. |
| POST | `bahmnicore/admin/upload/program` | `patientMatchingAlgorithm`, multipart `file` | Upload program CSV. multipart/form-data with a CSV in `file`. |
| POST | `bahmnicore/admin/upload/drug` | multipart `file` | Upload drug CSV. multipart/form-data with a CSV in `file`. |
| POST | `bahmnicore/admin/upload/concept` | multipart `file` | Upload concept CSV. multipart/form-data with a CSV in `file`. |
| POST | `bahmnicore/admin/upload/labResults` | `patientMatchingAlgorithm`, multipart `file` | Upload labResults CSV. multipart/form-data with a CSV in `file`. Needs the `bahmni.user.location` cookie (URL-encoded JSON {name,uuid}). |
| POST | `bahmnicore/admin/upload/conceptset` | multipart `file` | Upload conceptset CSV. multipart/form-data with a CSV in `file`. |
| POST | `bahmnicore/admin/upload/relationship` | multipart `file` | Upload relationship CSV. multipart/form-data with a CSV in `file`. |

## Reference Data

| Method | Path | Params / body | Notes |
|---|---|---|---|
| GET | `reference-data/all-samples/{{conceptUuid}}` |  | Reference data: all-samples. Used by the ERP/ELIS feeds. |
| GET | `reference-data/all-tests-and-panels/{{conceptUuid}}` |  | Reference data: all-tests-and-panels. Used by the ERP/ELIS feeds. |
| GET | `reference-data/department/{{conceptUuid}}` |  | Reference data: department. Used by the ERP/ELIS feeds. |
| GET | `reference-data/drug/{{conceptUuid}}` |  | Reference data: drug. Used by the ERP/ELIS feeds. |
| GET | `reference-data/panel/{{conceptUuid}}` |  | Reference data: panel. Used by the ERP/ELIS feeds. |
| GET | `reference-data/radiology/{{conceptUuid}}` |  | Reference data: radiology. Used by the ERP/ELIS feeds. |
| GET | `reference-data/resources/{{conceptUuid}}` |  | Reference data: resources. Used by the ERP/ELIS feeds. |
| GET | `reference-data/sample/{{conceptUuid}}` |  | Reference data: sample. Used by the ERP/ELIS feeds. |
| GET | `reference-data/test/{{conceptUuid}}` |  | Reference data: test. Used by the ERP/ELIS feeds. |
| GET | `reference-data/concepts` | `conceptName` | Concepts tree by name |
| GET | `reference-data/leafConcepts` | `conceptName` | Leaf concepts |
| GET | `reference-data/leafConceptNames` | `conceptNames` | Leaf concept names |
| GET | `reference-data/getChildConcepts` | `conceptNames` | Child concepts |
| GET | `reference-data/getConceptId` | `conceptNames` | Concept ids |
| POST | `reference-data/concept` | JSON body | Create concept |
| POST | `reference-data/conceptset` | JSON body | Create concept set |

## Postman walkthrough

1. **Import:** in Postman, Import, then pick `docs/api/bahmni-core.postman_collection.json`.
2. **Variables:** open the collection, go to Variables, and set `baseUrl`, `username` and `password`. For local Bahmni Docker the default `https://localhost/openmrs/ws/rest/v1` works. Turn off *SSL certificate verification* in Settings if you use the self-signed cert.
3. **Log in:** run `00 Auth / Login / get session`. You should get `"authenticated": true`.
4. **Collect UUIDs:** fill the other variables from core OpenMRS lookups, for example:
   - `GET {{baseUrl}}/patient?q=GAN&v=default` gives `patientUuid`
   - `GET {{baseUrl}}/visit?patient={{patientUuid}}&includeInactive=false` gives `visitUuid`
   - `GET {{baseUrl}}/location?tag=Login%20Location` gives `locationUuid`
   - `GET {{baseUrl}}/encountertype?q=Consultation` gives `encounterTypeUuid`
   - `GET {{baseUrl}}/provider?user={{userUuid}}` gives `providerUuid`
5. **Run requests.** Optional query params ship **disabled** in the collection; tick them to send them.

### Tip: save IDs automatically

Add this to a request's *Tests* tab (for example on `Create / update encounter transaction`) to chain calls:

```js
const r = pm.response.json();
pm.collectionVariables.set('encounterUuid', r.encounterUuid);
pm.collectionVariables.set('visitUuid', r.visitUuid);
pm.test('200 OK', () => pm.response.to.have.status(200));
```

### Worked examples

**Latest vitals for a patient**

```http
GET {{baseUrl}}/bahmnicore/observations?patientUuid={{patientUuid}}&concept=Vitals&scope=latest&numberOfVisits=1
Authorization: Basic c3VwZXJtYW46QWRtaW4xMjM=
```

**Record an observation (create encounter)**

```http
POST {{baseUrl}}/bahmnicore/bahmniencounter
Content-Type: application/json

{
  "patientUuid": "{{patientUuid}}",
  "visitType": "OPD",
  "encounterTypeUuid": "{{encounterTypeUuid}}",
  "locationUuid": "{{locationUuid}}",
  "encounterDateTime": null,
  "providers": [
    {
      "uuid": "{{providerUuid}}"
    }
  ],
  "observations": [
    {
      "concept": {
        "uuid": "{{conceptUuid}}"
      },
      "value": 70
    }
  ],
  "drugOrders": [],
  "orders": [],
  "extensions": {}
}
```

The response includes `encounterUuid` and `visitUuid`. Delete it again with `DELETE {{baseUrl}}/bahmnicore/bahmniencounter/{{encounterUuid}}?reason=test`.

**MPI search, then import (this branch)**

```http
GET  {{baseUrl}}/bahmnicore/search/mpipatient?q=john%20doe&gender=M&startIndex=0
GET  {{baseUrl}}/bahmnicore/search/mpipatient/exact?identifier=B1011-12345
POST {{baseUrl}}/bahmnicore/search/mpipatient?patientEcid=<ecid from search>
```

**Shared health record: find and import a CDA document**

```http
GET  {{baseUrl}}/bahmnicore/sharedhealthrecord?patientIdentifier={{patientIdentifier}}&fromDate=2026-01-01&toDate=2026-09-16&startIndex=0
POST {{baseUrl}}/bahmnicore/sharedhealthrecord?documentId=<id from search>
```

**Upload a CSV (encounters)**

In Postman: Body, form-data, key `file` (type *File*), then choose the CSV. Add header `Cookie: bahmni.user.location=%7B%22name%22%3A%22General%20Ward%22%2C%22uuid%22%3A%22<locationUuid>%22%7D`. Check progress with `GET {{baseUrl}}/bahmnicore/admin/upload/status`.

**The same thing with curl**

```bash
curl -k -u superman:Admin123 \
  'https://localhost/openmrs/ws/rest/v1/bahmnicore/visit/summary?visitUuid=<uuid>'
```

## Things to watch out for

- `GET bahmnicore/diagnosis/delete` **voids data** even though it is a GET.
- `bahmnicore/sharedhealthrecord` GET returns 500 if `startIndex` is missing, because `SharedHealthRecordSearchParams` calls `Integer.parseInt` on it.
- `bahmnicore/search/mpipatient` GET throws an NPE if `q` is missing (`searchParameters.getName().split`).
- MPI and HIE endpoints call `registrationcore` / the XDS service reflectively, so without the eRegister modules they return 400 or 500.
- `bahmnicore/bahmniobs` uses `patientUUID` (upper case); everything else uses `patientUuid`.
- Resource endpoints (`concept`, `order`, `bahmniorderset`, `bahmniprogramenrollment`, `entitymapping`, `personattributetype`, `encounter`) follow OpenMRS REST conventions: `v=ref|default|full|custom:(...)`, `limit`, `startIndex`, `s=<searchHandler>`, `POST /<resource>/<uuid>` to update, and `DELETE ?purge=true` to purge.
- The `calculateDose` and `send/email` body shapes come from external modules (rules engine, communication), so check field names against the module version you deploy.
