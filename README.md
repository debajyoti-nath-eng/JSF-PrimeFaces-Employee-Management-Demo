# JSF PrimeFaces Employee Management Demo

A small but complete **employee management** web application built with **Jakarta Faces 4.1** (JSF),
**PrimeFaces 16** and **OmniFaces 5** on Jakarta EE 11. It has a dashboard with charts, a lazy-loading employee
table with a create/edit dialog and exports, a departments page, a three-step "new hire" wizard (Faces Flows) and a
CSV import. It is meant for learning: each main Faces feature appears at least once, and the JavaDoc and comments
say where.

![Employees](docs/screenshots/employees.png)

## Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java (built and tested with JDK 21 LTS) | 21 |
| Web framework | Jakarta Faces, Eclipse Mojarra implementation (`org.glassfish:jakarta.faces`) | 4.1 / 4.1.24 |
| UI components | PrimeFaces, theme `saga-blue`, PrimeIcons | 16.0.5 |
| Faces utilities | OmniFaces (`@Param`, `Messages`, `Faces`, `o:importConstants`, `o:highlight`) | 5.5.9 |
| Dependency injection | Jakarta CDI 4.1 with Weld (`weld-servlet-core`) | 6.0.5.Final |
| Validation | Jakarta Validation 3.1 with Hibernate Validator | 9.1.6.Final |
| Persistence | Jakarta Persistence 3.2 with Hibernate ORM | 7.4.18.Final |
| Database | H2 in memory (default), PostgreSQL through a profile (tested with PostgreSQL 18) | 2.6.260 / driver 42.7.15 |
| Servlet container | Eclipse Jetty 12 (ee11, Servlet 6.1), embedded through `jetty-ee11-maven-plugin` | 12.1.16 |
| Charts | Chart.js (bundled with PrimeFaces), configured from Java with XDEV `chartjs-java-model` | 3.1.0 |
| Exports | Apache POI (Excel), OpenPDF (PDF), used by `p:dataExporter` | 5.5.1 / 2.4.1 |
| Logging | Log4j 2 with the SLF4J 2 bridge | 2.26.1 |
| Tests | JUnit Jupiter, HtmlUnit (HTTP level), Expressly (EL for Hibernate Validator in tests) | 6.1.3 / 5.10.0 / 6.0.0 |
| Build | Maven: compiler, Surefire, Failsafe, WAR plugins | 3.9.11 |

The versions are the latest stable releases on Maven Central as of December 2026. Weld 6 is the CDI 4.1 (Jakarta
EE 11) line; Weld 7 already targets CDI 5 / Jakarta EE 12.

### Component libraries: why PrimeFaces

* **PrimeFaces** is the actively maintained, full-featured component suite for Faces 4.x. Since version 16 its
  main jar is the Jakarta one, so there is no `jakarta` classifier any more (15.x still needed
  `<classifier>jakarta</classifier>`). Only the `saga-blue` theme is built in; other themes are separate artifacts
  or commercial.
* **RichFaces** reached end of life in 2016. It is built on the old `javax.faces` namespace (JSF 2.x) and does not
  work with Jakarta Faces 3 or 4. Do not use it for new work.
* **BootsFaces** (Bootstrap-based components) is still published, but releases are rare: the latest is 2.0.1
  from September 2024.
* **ButterFaces** is no longer maintained: its last release is 3.0.0.CR9 from 2018, built for JSF 2.x.
* **OmniFaces** is not a component suite but a utility library. It works with any of them and is used here next to
  PrimeFaces.

## Quick start

You need JDK 21 or newer and Maven 3.9 or newer. You do not need to install a database or a servlet container.

```bash
git clone https://github.com/debajyoti-nath-eng/JSF-PrimeFaces-Employee-Management-Demo.git
cd JSF-PrimeFaces-Employee-Management-Demo
mvn jetty:run
```

Open <http://localhost:8081/>. Port 8081 is the default because 8080 is often taken (by Jenkins, for example).
Choose another one with `-Djetty.port=8090`. Press `Ctrl+C` to stop.

To build, run all tests, start the application and run the integration tests against it:

```bash
mvn verify
```

This also produces `target/jsf-primefaces-employees.war`. The WAR carries Mojarra and Weld itself, so it runs on a
plain Servlet 6.1 container such as Tomcat 11 or Jetty 12 ee11. On a full Jakarta EE 11 server (WildFly,
GlassFish, Payara, Open Liberty) mark those two dependencies `provided` instead.

### Running against PostgreSQL

The `postgres` profile reads the connection from environment variables, so that no password is ever stored in
the project:

| Variable | Default |
|---|---|
| `HR_DB_URL` | `jdbc:postgresql://localhost:5432/testdb` |
| `HR_DB_USER` | `testuser` |
| `HR_DB_PASSWORD` | none, required |

```powershell
$env:HR_DB_PASSWORD = Read-Host "PostgreSQL password"
mvn -Ppostgres jetty:run
```

With PostgreSQL the schema is created or updated, never dropped. Every table name starts with `hr_`. The sample
data is loaded only if there are no departments yet.

## What the application does

| Screen | URL | Notes |
|---|---|---|
| Dashboard | `/` (`/dashboard.xhtml`) | Figures, three charts, quick search that opens the chosen employee, recent hires |
| Employees | `/employees.xhtml` | Lazy table: global and column filters, multi-column sorting, paging; create/edit dialog; delete confirmation; CSV, Excel and PDF export |
| Employee details | `/employee.xhtml?id=7` | Bookmarkable GET page; unknown id gives a 404 page |
| Departments | `/departments.xhtml` | Plain `h:` components with `f:ajax`: add (post/redirect/get), delete if unused, "who works where" |
| New hire | menu *New hire* | Faces Flow wizard: person, job, review; the draft survives Back and Next |
| Import | menu *Import* | Protected view (CSRF token in the link); `p:fileUpload` of a CSV file, rejected lines listed with the reason. Try [`docs/sample-import.csv`](docs/sample-import.csv) |

Use the language menu to switch between English, French and German. The first language comes from the browser.

| | |
|---|---|
| ![Dashboard](docs/screenshots/dashboard.png) | ![Validation in the dialog](docs/screenshots/employee-dialog-validation.png) |
| ![Employee details](docs/screenshots/employee-details.png) | ![Departments](docs/screenshots/departments.png) |
| ![New hire wizard, review step](docs/screenshots/onboarding-review.png) | ![CSV import result](docs/screenshots/import-result.png) |

![Employees in French](docs/screenshots/employees-fr.png)

## Faces features and where to find them

| Feature | Where |
|---|---|
| Facelets templating: `ui:composition`, `ui:define`, `ui:insert`, `ui:include`, `ui:repeat` | [`layout.xhtml`](src/main/webapp/WEB-INF/templates/layout.xhtml), every page |
| Composite components with attributes, facets and `cc.attrs` | [`resources/hr/`](src/main/webapp/resources/hr): `statCard`, `statusTag`, `field` |
| `@RequestScoped` beans | [`DashboardBean`](src/main/java/com/example/hr/web/beans/DashboardBean.java), [`DepartmentsBean`](src/main/java/com/example/hr/web/beans/DepartmentsBean.java), [`EmployeeDetailsBean`](src/main/java/com/example/hr/web/beans/EmployeeDetailsBean.java) |
| `@ViewScoped` beans (state across AJAX requests of one page) | [`EmployeesBean`](src/main/java/com/example/hr/web/beans/EmployeesBean.java), [`ImportBean`](src/main/java/com/example/hr/web/beans/ImportBean.java) |
| `@SessionScoped` bean | [`LocaleBean`](src/main/java/com/example/hr/web/beans/LocaleBean.java) |
| `@FlowScoped` and Faces Flows (XML flow definition, flow returns, `jakarta.faces.CLIENT_WINDOW_MODE=url`) | [`OnboardingBean`](src/main/java/com/example/hr/web/flow/OnboardingBean.java), [`onboarding/`](src/main/webapp/onboarding) |
| Implicit navigation, `faces-redirect=true`, and navigation rules in `faces-config.xml` | `DepartmentsBean.create`, menu items in `layout.xhtml`, [`faces-config.xml`](src/main/webapp/WEB-INF/faces-config.xml) |
| View parameters and view actions: `f:viewParam`, `f:viewAction`, OmniFaces `@Param` | `dashboard.xhtml` (`f:viewParam`), `employee.xhtml` + `EmployeeDetailsBean` (`@Param`, `f:viewAction`) |
| Custom converters: `@FacesConverter(forClass=...)`, named, CDI-managed (`managed = true`) | [`web/converter/`](src/main/java/com/example/hr/web/converter) |
| Custom validator with an attribute, CDI-managed | [`UniqueEmailValidator`](src/main/java/com/example/hr/web/validator/UniqueEmailValidator.java) |
| Bean Validation: built-in constraints, a custom constraint, translated `ValidationMessages` | [`Employee`](src/main/java/com/example/hr/model/Employee.java), [`EmployeeCode`](src/main/java/com/example/hr/model/constraint/EmployeeCode.java), [`ValidationMessages*.properties`](src/main/resources/ValidationMessages.properties) |
| Standard validators and converters: `f:validateLength`, `f:convertDateTime`, `f:convertNumber`, `p:validateFile` | `departments.xhtml`, `employees.xhtml`, `admin/import.xhtml` |
| i18n: resource bundle `#{msg}`, message bundle that replaces the standard Faces messages, `f:view locale` | [`messages*.properties`](src/main/resources/com/example/hr/i18n/messages.properties), `faces-config.xml` |
| Locale for the whole lifecycle (custom `ViewHandler`) | [`HrViewHandler`](src/main/java/com/example/hr/web/faces/HrViewHandler.java) |
| Standard AJAX: `f:ajax` with `execute`, `render`, `listener` | `departments.xhtml`, language menu in `layout.xhtml` |
| PrimeFaces AJAX: `p:ajax`, `process`/`update`, `p:autoUpdate`, `oncomplete`, `p:ajaxStatus` | `employees.xhtml`, `dashboard.xhtml`, `layout.xhtml` |
| Lazy `p:dataTable` with sorting, filtering and pagination done in the database (Criteria API) | [`EmployeeLazyDataModel`](src/main/java/com/example/hr/web/beans/EmployeeLazyDataModel.java), [`EmployeeService`](src/main/java/com/example/hr/service/EmployeeService.java) |
| CRUD in a `p:dialog`, a second `p:dialog` to confirm deletes, `p:growl` messages | `employees.xhtml`, `EmployeesBean` |
| `p:fileUpload` (advanced, drag and drop, size and type checks) | [`admin/import.xhtml`](src/main/webapp/admin/import.xhtml), [`CsvImportService`](src/main/java/com/example/hr/service/CsvImportService.java) |
| `p:chart` (bar, doughnut, line) | `dashboard.xhtml`, [`ChartFactory`](src/main/java/com/example/hr/web/beans/ChartFactory.java) |
| `p:autoComplete` (quick search, manager picker with a converter), `p:datePicker`, `p:inputNumber`, `p:selectOneMenu` | `dashboard.xhtml`, `employees.xhtml`, `onboarding/job.xhtml` |
| `p:dataExporter` to CSV, Excel (streaming) and PDF, with `exportValue` | `employees.xhtml` |
| Dashboard layout with cards and charts | [`dashboard.xhtml`](src/main/webapp/dashboard.xhtml), [`app.css`](src/main/webapp/resources/css/app.css) |
| Phase listener | [`PhaseTimingListener`](src/main/java/com/example/hr/web/faces/PhaseTimingListener.java) (DEBUG log of each phase's duration) |
| Custom exception handler: expired views, flow pages outside their flow, 403, 404, 500 with an error id; works for AJAX too | [`HrExceptionHandler`](src/main/java/com/example/hr/web/faces/HrExceptionHandler.java) |
| CSRF protection: `jakarta.faces.ViewState` on every POST, protected view for the import page | `faces-config.xml` (`protected-views`), `layout.xhtml` |
| Flash scope across redirects | `DepartmentsBean`, `OnboardingBean`, `HrExceptionHandler` |
| CDI producers and an `@Observes @Initialized(ApplicationScoped.class)` startup hook | [`JpaProducer`](src/main/java/com/example/hr/persistence/JpaProducer.java), [`DataSeeder`](src/main/java/com/example/hr/persistence/DataSeeder.java), [`StartupConfig`](src/main/java/com/example/hr/web/faces/StartupConfig.java) |

### The "save employee" AJAX request

```
p:commandButton "Save"   process="dialogContent @this"   update="dialogContent :listForm:employees"
  Restore View          the @ViewScoped EmployeesBean is still there
  Apply Request Values  only the dialog's inputs are decoded
  Process Validations   PhoneNumberConverter, DepartmentConverter, EmployeeConverter (manager),
                        UniqueEmailValidator, then Bean Validation on each property
                        any error: messages next to the fields, PrimeFaces gets validationFailed=true
  Update Model Values   values copied into the Employee being edited
  Invoke Application    EmployeesBean.save() -> EmployeeService.save() (duplicate checks, optimistic locking)
  Render Response       partial response: the dialog content, the table and the growl (p:autoUpdate)
oncomplete: the dialog closes unless validation failed
```

## Project layout

```
src/main/java/com/example/hr
├── model/            JPA entities (Employee, Department), EmployeeStatus, custom constraint @EmployeeCode
├── persistence/      Database (H2 / PostgreSQL), CDI producers for EntityManagerFactory and Validator, DataSeeder
├── service/          EmployeeService (Criteria API search), DepartmentService, CsvImportService, records, exceptions
└── web/
    ├── beans/        page beans for every scope, lazy data model, chart builder, LocaleBean
    ├── flow/         OnboardingBean (@FlowScoped)
    ├── converter/    Faces converters
    ├── validator/    Faces validator
    └── faces/        exception handler, view handler, phase listener, bundles, Faces/OmniFaces setup
src/main/resources    persistence.xml, log4j2.xml, messages*.properties, ValidationMessages*.properties
src/main/webapp
├── WEB-INF/          web.xml, faces-config.xml, beans.xml, templates/layout.xhtml
├── resources/        hr/ composite components, css/app.css
├── onboarding/       the Faces Flow: onboarding-flow.xml and its three pages
├── admin/import.xhtml, error/*.xhtml
└── dashboard.xhtml, employees.xhtml, employee.xhtml, departments.xhtml
src/test/java/com/example/hr
├── service/, model/, persistence/, web/   JUnit Jupiter unit tests, each on a private in-memory H2 database
└── it/               EmployeeAppIT + FacesClient: HTTP tests against Jetty, run by Failsafe in mvn verify
```

## Tests

`mvn verify` runs:

* **40 unit tests** (Surefire): the services against a private in-memory H2 database each, Bean Validation of the
  entities (also in French and German), the CSV import, the converters, the chart JSON, the lazy model's filter
  mapping and a check that every message key exists in every language.
* **15 integration tests** (Failsafe): `jetty:start` launches the application on port 18082 in the
  `pre-integration-test` phase. `EmployeeAppIT` then goes through every screen: lazy paging and filtering, the
  dialog's validation and save, the custom validator on blur, edit and delete, the three exports, the details and
  404 pages, the protected view and its token, the file upload, the departments page, the whole Faces Flow,
  the language switch, an expired view state and some security basics.

The integration tests talk HTTP rather than driving a browser. HtmlUnit's JavaScript engine cannot run the
ES2015+ code of PrimeFaces 16, so HtmlUnit loads pages and submits forms with JavaScript switched off, and
[`FacesClient`](src/test/java/com/example/hr/it/FacesClient.java) sends the AJAX requests the PrimeFaces and
Faces scripts would send (`jakarta.faces.partial.*` parameters and the `Faces-Request: partial/ajax` header).
The server runs the real lifecycle and the tests check its partial responses. For tests in a real browser, add
Selenium or Playwright.

## Notes

* URLs carry a `jfwid` parameter. That is the Faces client window id, needed by Faces Flows
  (`jakarta.faces.CLIENT_WINDOW_MODE=url` in `web.xml`).
* `jakarta.faces.PROJECT_STAGE` is `Production`, so Facelets pages are cached: restart `mvn jetty:run` after
  changing an `.xhtml` file. Faces resources (CSS, scripts) are sent with long cache headers, so after changing
  `app.css` reload the page while bypassing the cache (`Ctrl+F5`).
* There is no JTA on a plain servlet container: the services use JPA 3.2's
  `EntityManagerFactory.callInTransaction` / `runInTransaction`. Hibernate's built-in connection pool is fine for a
  demo; use a real pool (HikariCP, Agroal) or a container `DataSource` in production.
* There is no login. Add Jakarta Security (`@CustomFormAuthenticationMechanismDefinition`) or a container realm
  before using anything like this for real data.

## License

[MIT](LICENSE)

## Documentation

- [Architecture overview](docs/ARCHITECTURE.md) - system context, technology layers, components, data model, runtime flows, deployment, and quality attributes.
- [Business and functional overview](docs/BUSINESS.md) - business capabilities, personas, employee lifecycle, onboarding, CSV import, rules, reporting, and scope.
