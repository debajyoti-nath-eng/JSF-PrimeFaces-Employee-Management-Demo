# Architecture Overview

**Application:** JSF PrimeFaces Employee Management Demo  
**Audience:** Developers, solution architects, reviewers, and maintainers  
**Style:** Jakarta EE 11 monolithic web application with resource-local persistence

## 1. Executive summary

The application is a browser-based HR employee record system that demonstrates Jakarta Faces 4.1 and PrimeFaces 16 in a complete, deployable WAR. It combines server-rendered pages, AJAX interactions, Jakarta CDI, Jakarta Bean Validation, Jakarta Persistence, and a relational database.

```mermaid
flowchart LR
    U["👤 HR User"] --> B["🌐 Browser"]
    B -->|"HTTP / XHTML / AJAX"| W["🏢 Jakarta Web Application"]
    W --> S["🧠 Application Services"]
    S --> P["🗄️ H2 or PostgreSQL"]
    W --> E["📤 CSV, Excel, PDF exports"]

    style U fill:#DDEBFF,stroke:#2F75B5,color:#1F1F1F
    style B fill:#E8F3FF,stroke:#5B9BD5
    style W fill:#FFF2CC,stroke:#BF9000
    style S fill:#E2F0D9,stroke:#70AD47
    style P fill:#FCE4D6,stroke:#C55A11
    style E fill:#E4DFEC,stroke:#7030A0
```

The default runtime uses Jetty 12 and an in-memory H2 database. A PostgreSQL profile can replace H2 without changing application code.

## 2. Architecture principles

| Principle | Implementation |
|---|---|
| Server-side state and rendering | Jakarta Faces/Mojarra lifecycle, server-side view state, Facelets templates |
| Clear responsibility boundaries | Faces beans for presentation; application services for business operations; JPA entities for persistence |
| Transactional database access | Resource-local JPA transactions through `EntityManagerFactory.callInTransaction` and `runInTransaction` |
| Validation at every trust boundary | Bean Validation on entities, CDI/Faces validators, and explicit duplicate checks in services |
| Stable paging and sorting | Criteria API queries with allowlisted sort fields and an ID tie-breaker |
| Localization | English, French, and German resource bundles with session-aware locale selection |
| Fail safely | Typed exceptions, a custom Faces exception handler, localized messages, and 404/500 views |

## 3. Technology view

```mermaid
flowchart TB
    subgraph C["Presentation"]
        FX["Jakarta Faces 4.1 / Mojarra"]
        PF["PrimeFaces 16"]
        OF["OmniFaces 5"]
        FL["Facelets and Composite Components"]
    end

    subgraph D["Application"]
        CD["CDI 4.1 / Weld"]
        BE["View / Request / Session / Flow beans"]
        SV["Employee, Department, CSV services"]
        VA["Bean / Faces validation"]
    end

    subgraph P["Persistence"]
        JP["Jakarta Persistence 3.2"]
        HB["Hibernate ORM 7"]
        JH["H2 / PostgreSQL"]
    end

    FX --> CD --> BE
    PF --> FX
    OF --> FX
    FL --> FX
    BE --> SV --> VA
    SV --> JP --> HB --> JH
```

| Layer | Responsibility | Key classes |
|---|---|---|
| Servlet and Faces | Lifecycle, routing, AJAX, multipart upload, protected views, localization | `FacesServlet`, `faces-config.xml`, `web.xml` |
| Presentation | Pages, dialogs, charts, lazy tables, wizard, composites | `*.xhtml`, `DashboardBean`, `EmployeesBean`, `OnboardingBean` |
| Application | CRUD, filtering, reports, CSV processing, business rules | `EmployeeService`, `DepartmentService`, `CsvImportService` |
| Domain | Employee and department data plus constraints | `Employee`, `Department`, `EmployeeStatus` |
| Persistence | Entity mapping, transactions, schema setup, seeding | `JpaProducer`, `Database`, `DataSeeder`, JPA |

## 4. Runtime containers

```mermaid
C4Container
    title Employee Management - Runtime Container View
    Person(hr, "HR Operator")
    Container(browser, "Web Browser", "HTML, CSS, JavaScript", "Displays Facelets UI and sends AJAX requests")
    Container(war, "Employee Management WAR", "Jakarta EE 11 / Servlet 6.1", "Faces pages, CDI beans, services, validation")
    ContainerDb(h2, "H2 Database", "In-memory", "Default demo data and private test databases")
    ContainerDb(pg, "PostgreSQL", "Optional profile", "Persistent relational employee and department data")
    Rel(hr, browser, "Uses")
    Rel(browser, war, "HTTP / Faces AJAX")
    Rel(war, h2, "JDBC", "Default")
    Rel(war, pg, "JDBC", "postgres profile")
```

The WAR is not tied to a single application-server runtime: Mojarra and Weld are bundled for plain Servlet 6.1 containers. Jetty 12 is used for local execution and integration tests. In a full Jakarta EE server, the container-provided implementations can replace these bundled dependencies.

## 5. Component structure

```mermaid
flowchart LR
    subgraph W["Web / Flow"]
        DB["DashboardBean"]
        EB["EmployeesBean"]
        DE["EmployeeDetailsBean"]
        DP["DepartmentsBean"]
        IB["ImportBean"]
        OB["OnboardingBean"]
        LD["EmployeeLazyDataModel"]
    end

    subgraph S["Application Services"]
        ES["EmployeeService"]
        DS["DepartmentService"]
        CS["CsvImportService"]
    end

    subgraph M["Domain"]
        EM["Employee"]
        DM["Department"]
        ST["EmployeeStatus"]
    end

    DB --> ES
    EB --> ES
    EB --> LD
    LD --> ES
    DE --> ES
    DP --> DS
    IB --> CS
    OB --> ES
    OB --> DS
    CS --> ES
    CS --> DS
    ES --> EM
    DS --> DM
    EM --> DM
    EM --> ST
```

### Bean scope choices

| Scope | Use |
|---|---|
| `@RequestScoped` | Dashboard, department view operations, bookmarkable employee details |
| `@ViewScoped` | Employee table/dialog state and CSV import state |
| `@SessionScoped` | Selected UI language |
| `@FlowScoped("onboarding")` | Three-step new-hire draft |
| `@ApplicationScoped` | Services, database factory, seeding and validators |

## 6. Data model

```mermaid
erDiagram
    DEPARTMENT ||--o{ EMPLOYEE : "employs"
    EMPLOYEE o|--o| EMPLOYEE : "managed by"

    DEPARTMENT {
        bigint id PK
        varchar code UK "2-5 uppercase letters"
        varchar name "maximum 80 characters"
        varchar location "optional, maximum 80 characters"
        bigint version "optimistic lock"
    }

    EMPLOYEE {
        bigint id PK
        varchar code UK "E-####"
        varchar first_name "required"
        varchar last_name "required"
        varchar email UK "required"
        varchar phone "optional"
        varchar job_title "required"
        date hire_date "past or present"
        decimal salary "10,000 to 1,000,000"
        varchar status "ACTIVE / ON_LEAVE / TERMINATED"
        bigint department_id FK
        bigint manager_id FK
        bigint version "optimistic lock"
    }
```

### Business constraints

- Employee and department codes are unique.
- Employee e-mail addresses are unique, with case-insensitive application checks.
- Every employee belongs to exactly one department.
- A manager can only be a non-terminated employee and cannot manage themselves.
- Deleting an employee clears that employee's direct reports' manager references.
- A department cannot be deleted while any employee belongs to it.
- JPA `@Version` fields detect stale updates.

## 7. Key request flows

### Save employee

```mermaid
sequenceDiagram
    actor User
    participant Page as Faces / PrimeFaces
    participant Bean as EmployeesBean
    participant Service as EmployeeService
    participant JPA as Hibernate / JPA
    participant DB as Database

    User->>Page: Submit employee dialog
    Page->>Page: Restore view and decode AJAX inputs
    Page->>Page: Convert and validate fields
    alt Validation fails
        Page-->>User: Field and dialog messages
    else Validation succeeds
        Page->>Bean: Invoke save()
        Bean->>Service: save(employee)
        Service->>Service: Check duplicate email/code and manager
        Service->>JPA: Persist or merge
        JPA->>DB: Insert/update transaction
        alt Concurrent update detected
            DB-->>Service: OptimisticLockException
            Service-->>Bean: Employee stale business error
            Bean-->>User: Refresh/retry message
        else Success
            DB-->>JPA: Committed employee
            JPA-->>Service: Detached saved entity
            Service-->>Bean: Saved employee
            Bean-->>Page: Table, dialog, growl update
            Page-->>User: Confirmation
        end
    end
```

### Lazy employee search

```mermaid
flowchart LR
    A["User sorts, filters, or pages"] --> B["PrimeFaces LazyDataModel"]
    B --> C["EmployeeFilter + SortOrder"]
    C --> D["EmployeeService.count()"]
    C --> E["EmployeeService.search()"]
    D --> F["Criteria COUNT query"]
    E --> G["Allowlisted Criteria sort + predicates"]
    F --> H["Relational database"]
    G --> H
    H --> I["Paged detached employee entities"]
    I --> J["Updated data table"]
```

## 8. New-hire Faces Flow

```mermaid
flowchart TD
    A["Enter /onboarding/onboarding.xhtml"] --> B["Start flow"]
    B --> C["Create @FlowScoped draft"]
    C --> D["Person step"]
    D --> E{"Next"}
    E -->|Valid| F["Job step"]
    E -->|Invalid| D
    F --> G{"Next"}
    G -->|Valid| H["Review step"]
    G -->|Invalid| F
    H --> I{"Action"}
    I -->|Back| F
    I -->|Cancel| J["Return: home"]
    I -->|Finish| K["EmployeeService.save"]
    K --> L["Return: employees"]
    J --> M["Destroy flow scope"]
    L --> M
```

The flow definition is `onboarding-flow.xml`; the flow client-window id is represented by the `jfwid` request parameter. Cancel and finish destroy the flow-scoped draft, while Back and Next preserve it.

## 9. CSV import design

```mermaid
flowchart TD
    A["Upload UTF-8 CSV"] --> B["Verify header"]
    B --> C{"Valid header?"}
    C -->|No| D["Return header error"]
    C -->|Yes| E["Parse up to 500 data lines"]
    E --> F["Parse fields and department"]
    F --> G["Bean Validation"]
    G --> H{"Duplicates or violations?"}
    H -->|Yes| I["Add line number and reason"]
    H -->|No| J["Add to valid batch"]
    I --> E
    J --> E
    E --> K["Persist valid rows in one transaction"]
    K --> L["Return imported count and rejected rows"]
```

Import behavior is all-or-nothing only for the valid batch: valid rows are persisted together, and invalid rows are reported individually. CSV fields cannot contain commas. The maximum size is 1 MB and the maximum request size is 2 MB.

## 10. Deployment and configuration

```mermaid
flowchart TB
    subgraph Local["Default local profile"]
        LJ["Jetty 12 ee11"]
        LH["H2 in-memory"]
        LS["Seed 6 departments and 64 employees"]
        LJ --> LH --> LS
    end

    subgraph Postgres["PostgreSQL profile"]
        PJ["Jetty 12 ee11"]
        PG["PostgreSQL testdb"]
        PU["HR_DB_* environment variables"]
        PJ --> PU --> PG
    end
```

| Profile | Schema behavior | Data behavior |
|---|---|---|
| H2 default | Drop and create | Sample data seeded on startup |
| PostgreSQL | Create or update | No drops; sample data only when departments are absent |

Database configuration is isolated in `Database.java`. `hr.db=postgres` requires `HR_DB_PASSWORD`; URL and user default to local test database values.

## 11. Security and reliability

- Every Faces POST uses server-side random view state for CSRF protection.
- The import page is a protected view and requires a Faces-generated link/token.
- Session cookies are HTTP-only with `SameSite=Lax`; sessions expire after 30 minutes.
- Server state is intentionally minimal; no authentication or authorization roles are implemented in the demo.
- The custom exception handler distinguishes flow, view-state, 403, 404, and 500 failures and supports AJAX responses.
- `@Version` fields reduce lost-update risk.
- File upload is constrained by size and request limits.
- Template and resource source locations are not directly downloadable.

This demo is suitable for learning and controlled environments. It must not be used with real employee data until authentication, authorization, audit logging, secret management, backups, and production transaction/connection infrastructure are added.

## 12. Observability and testing

- `PhaseTimingListener` logs each Faces lifecycle phase duration at DEBUG level.
- Log4j 2 provides application logging.
- Unit tests cover entities, services, persistence, validation, CSV import, web helpers, and lazy-model mapping.
- Failsafe integration tests start the real application on a separate Jetty port and exercise pages, AJAX behavior, exports, upload, flows, localization, and error paths.
- Maven phases separate fast unit tests from HTTP-level integration tests.

## 13. Known architectural trade-offs

| Trade-off | Impact | Production direction |
|---|---|---|
| Monolithic WAR | Simple deployment and learning; limited independent scaling | Split APIs/services only when operational need is proven |
| Server-side Faces state | Strong state consistency; server memory cost | Clustered/replicated view state or a stateless frontend |
| Resource-local transactions | Suitable for plain servlet containers | JTA or a managed transaction strategy on a full server |
| EAGER employee/department relationships | Simple detached reads; potentially heavier graphs | Review fetch plans and use DTOs for reporting |
| No authentication | Fast demonstration setup | Add Jakarta Security and role-based authorization |
| Embedded/simple connection pool | Suitable for demo | Add a production pool, backups, metrics, and failover |

