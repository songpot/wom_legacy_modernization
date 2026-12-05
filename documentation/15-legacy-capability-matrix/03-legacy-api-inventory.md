# 03 — Legacy API inventory

## SOAP and web entry points

`legacy/java/cat_wom/WEB-INF/web.xml` maps `/services/*`, `*.jws`, `/servlet/AxisServlet`, `/servlet/AdminServlet`; `server-config.wsdd` contains 44 service entries, with active/commented entries distinguished in [entry points](../01-discovery/02-entry-points.md). Most services expose `allowedMethods="*"`. Do not treat every generated Axis service as an approved external API.

The training PDF catalogues 24 operations / 26 endpoints including two PHP SOAP APIs. The [API catalog](../11-api-documentation-analysis/api-catalog.md) records names, endpoint/port, intent, page and XLSX testcase row where available. Coverage is summarized in [document inventory](../11-api-documentation-analysis/document-inventory.md).

| Endpoint family | Evidence | Contract state |
|---|---|---|
| Huawei CBS BC services (32 exposed services in WSDD) | `legacy/java/cat_wom/WEB-INF/server-config.wsdd`; generated `com/huawei/www/bme/cbsinterface/bcservices/**` | Legacy endpoint config confirmed; exact active operation/version/consumer must be confirmed |
| Huawei CBS AR/UVC/WO services | WSDD; generated `arservices/**`, `uvcservices/**`, `woservices/**`; `WoUtil` | Present in code; approved live contract unknown |
| Callback SOAP | `CallBackWebServiceServiceSoapBindingImpl`, WSDD | Inbound endpoint confirmed; auth and exact side effects unclear |
| HSS9860 SOAP wrapper | `HSS9860SoapBindingSkeleton`, `com/png/service/hlr/HSS9860.java` | Source confirmed; live deployment and contract unknown |
| PHP QueryMultiSim | `legacy/php/cat_rtc_om/query_msim_ws.php`, PDF p61–62 | Training-document contract; no modern adapter |
| PHP QueryValidity | `legacy/php/cat_rtc_om/query_validity_ws.php`, PDF p101–103 | Training-document contract; no modern adapter |
| PHP HTTP endpoints | `legacy/php/cat_rtc_om/*.php`; 120 distinct module names in prior inventory | Inventory is module candidate list; request methods/auth/contracts not normalized to REST spec |
| Generic SQL bridge | `getdata.php`, `execData.php`, `showDropdown.php`, `getsequence.php` | Dynamic table/column/criteria/value inputs; not a safe API contract for replication |
| JWS/JSP/admin/monitor | `web.xml`, `*.jws`, `/servlet/AdminServlet`, `/SOAPMonitor` | Legacy exposure confirmed; deployment reachability not verified |

The training catalog's 26 are not additive to all WSDD services or PHP modules. The PDF is V0.1/training material and has no attached WSDL/XSD, incomplete response tables, and internal contradictions. It is `LEGACY_DOCUMENT`/candidate contract evidence, not `COMPATIBILITY_VERIFIED`. See [API compatibility matrix](07-api-compatibility-matrix.md).
