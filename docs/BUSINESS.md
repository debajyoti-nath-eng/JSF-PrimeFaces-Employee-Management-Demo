# Business and Functional Overview

**Application:** JSF PrimeFaces Employee Management Demo  
**Primary business goal:** Provide a practical HR record-management experience for maintaining employees and departments and reviewing workforce information.

## 1. Business purpose

The system gives an HR operator a single workspace for:

- Maintaining an accurate employee directory.
- Organizing employees under departments and line managers.
- Recording employment details and status.
- Reviewing workforce size, salary, hiring trends, and departmental distribution.
- Creating new hires through a guided workflow.
- Importing employee records in controlled batches.

```mermaid
mindmap
  root((Employee Management))
    Workforce
      Employee records
      Status
      Line management
    Organization
      Departments
      Locations
      Department headcount
    Reporting
      Status summary
      Hiring trend
      Department headcount
      Average salary
    Operations
      Search and filter
      Create and edit
      Export
      CSV import
      New-hire onboarding
```

## 2. Intended users

| Persona | Needs | Main capabilities |
|---|---|---|
| HR administrator | Maintain accurate people and organization records | Create, edit, delete, search, onboard, and import employees |
| HR analyst | Understand workforce composition | Dashboard, charts, filters, exports |
| Department manager | View team and department structure | Search employees, view details, select managers |
| Application reviewer | Learn and assess Jakarta Faces patterns | Navigate all demo features and screens |

The demo currently has no login or role model. In a real deployment, read and write permissions should be assigned by role.

## 3. Business capabilities

```mermaid
flowchart LR
    A["HR Operations"] --> B["Manage Departments"]
    A --> C["Manage Employees"]
    A --> D["Onboard New Hires"]
    A --> E["Import Employees"]
    A --> F["Analyze Workforce"]

    B --> B1["Add department"]
    B --> B2["View department headcount"]
    B --> B3["Delete unused department"]

    C --> C1["Search and filter"]
    C --> C2["Create and edit"]
    C --> C3["View details"]
    C --> C4["Delete"]

    D --> D1["Enter personal data"]
    D --> D2["Assign job and manager"]
    D --> D3["Review and save"]

    E --> E1["Validate CSV"]
    E --> E2["Report rejected lines"]
    E --> E3["Persist valid records"]

    F --> F1["Headcount"]
    F --> F2["Status"]
    F --> F3["Hiring trends"]
    F --> F4["Salary and exports"]
```

## 4. Core business entities

```mermaid
erDiagram
    DEPARTMENT ||--o{ EMPLOYEE : "contains"
    EMPLOYEE o|--o{ EMPLOYEE : "manages"

    DEPARTMENT {
        string code
        string name
        string location
    }

    EMPLOYEE {
        string code
        string fullName
        string email
        string jobTitle
        date hireDate
        decimal salary
        enum status
    }
```

### Department

A department represents an organizational unit. It has a short uppercase code, a descriptive name, and an optional location.

Examples:

| Code | Name | Location |
|---|---|---|
| ENG | Engineering | Berlin |
| SAL | Sales | London |
| MKT | Marketing | Paris |
| HR | Human Resources | London |
| FIN | Finance | Zurich |
| SUP | Customer Support | Lisbon |

### Employee

An employee represents a person employed by the organization. The employee record includes personal and HR fields: staff code, name, e-mail, phone, job title, hire date, salary, employment status, department, and optional line manager.

### Employment status

```mermaid
stateDiagram-v2
    [*] --> ACTIVE: Hire
    ACTIVE --> ON_LEAVE: Leave begins
    ON_LEAVE --> ACTIVE: Leave ends
    ACTIVE --> TERMINATED: Employment ends
    ON_LEAVE --> TERMINATED: Employment ends
    TERMINATED --> [*]
```

| Status | Meaning | Dashboard headcount? | Manager suggestions? |
|---|---|---|---|
| ACTIVE | Currently working | Yes | Yes |
| ON_LEAVE | Employed but absent on leave | Yes | Yes |
| TERMINATED | Employment ended | No | No |

## 5. Employee lifecycle

```mermaid
journey
    title Employee record lifecycle
    section Create
      Open employee dialog or onboarding: 5: HR
      Enter employee data: 4: HR
      Receive validation feedback: 3: HR
      Save employee: 5: HR
    section Maintain
      Search or open details: 5: HR
      Update job, manager, status, or salary: 4: HR
      Resolve stale or duplicate data: 3: HR
    section End
      Terminate employee status or delete record: 4: HR
      Clear direct-report managers: 5: System
```

### Create

An employee can be created in the employee dialog or in the three-step new-hire flow. The system:

1. Generates a suggested staff code.
2. Requires a unique staff code and e-mail address.
3. Requires a department and valid employment details.
4. Prevents the employee from being their own manager.
5. Saves the record and confirms success.

### Maintain

The employee table supports:

- Global text search.
- Column-specific filtering.
- Department and status filtering.
- Multi-column sorting.
- Paging.
- CSV, Excel, and PDF export.
- Edit and delete actions.

### End

The system distinguishes between changing an employee to `TERMINATED` and deleting the employee record:

- **Termination status** preserves the employee's historical record.
- **Deletion** removes the record and clears the manager reference of any employee who reported to it.

## 6. New-hire onboarding process

```mermaid
flowchart TD
    S["Start new hire"] --> P["Step 1: Personal details"]
    P --> J["Step 2: Job details"]
    J --> R["Step 3: Review"]
    R --> V{"Confirm data?"}
    V -->|Back| J
    V -->|Cancel| C["Discard draft"]
    V -->|Finish| SV["Save employee"]
    SV --> OK{"Save accepted?"}
    OK -->|No| R
    OK -->|Yes| L["Employee list + success message"]
```

The onboarding wizard preserves a draft while moving backward and forward. It does not create an employee until the final confirmation.

## 7. CSV import process

### Accepted format

The first row must contain this exact header:

```text
code,firstName,lastName,email,jobTitle,department,hireDate,salary,status
```

Each record is a comma-separated row with nine fields and no comma inside a field.

| Column | Required | Rules |
|---|---|---|
| `code` | Yes | Employee code format and uniqueness |
| `firstName` | Yes | Maximum 60 characters |
| `lastName` | Yes | Maximum 60 characters |
| `email` | Yes | Valid, unique e-mail; maximum 120 characters |
| `jobTitle` | Yes | Maximum 80 characters |
| `department` | Yes | Existing department code |
| `hireDate` | Yes | ISO local date such as `2026-01-31` |
| `salary` | Yes | Numeric, 10,000 to 1,000,000 |
| `status` | No | `ACTIVE`, `ON_LEAVE`, or `TERMINATED`; defaults to `ACTIVE` |

```mermaid
flowchart LR
    A["Upload CSV"] --> B["Check header"]
    B --> C["Validate each row"]
    C --> D{"Row valid?"}
    D -->|Yes| E["Collect in valid batch"]
    D -->|No| F["Record line number and reason"]
    E --> G["Persist valid records"]
    F --> H["Display rejected lines"]
    G --> H
```

At most 500 data lines are processed in one file. Valid rows are saved together; rejected rows do not block the valid rows.

## 8. Department management process

```mermaid
sequenceDiagram
    actor HR as HR Operator
    participant UI as Department Page
    participant S as DepartmentService
    participant DB as Database

    HR->>UI: Enter code, name, location
    UI->>S: create(department)
    S->>DB: Check duplicate code
    alt Code is duplicate
        DB-->>S: Existing department
        S-->>UI: Localized duplicate error
    else Code is unique
        DB-->>S: Department persisted
        S-->>UI: New department in list
    end
    HR->>UI: Request deletion
    UI->>S: delete(id)
    S->>DB: Count assigned employees
    alt Employees exist
        S-->>UI: Department is in use
    else No employees
        DB-->>S: Department removed
        S-->>UI: Updated department list
    end
```

## 9. Dashboard and management reporting

The dashboard gives a current operational view of the workforce:

| Figure | Business question |
|---|---|
| Headcount | How many employees are active or on leave? |
| Department count | How many organizational units exist? |
| Average salary | What is the current average salary for non-terminated employees? |
| Status chart | How is the workforce distributed across active, leave, and terminated statuses? |
| Department chart | How many employees are in each department? |
| Hiring trend | How has the employee population grown over calendar years? |
| Recent hires | Which employees have most recently joined? |

```mermaid
flowchart LR
    DB["HR data"] --> HC["Headcount"]
    DB --> ST["Status distribution"]
    DB --> DP["Department distribution"]
    DB --> HY["Hires per year"]
    DB --> SA["Average salary"]
    HC --> DASH["Dashboard"]
    ST --> DASH
    DP --> DASH
    HY --> DASH
    SA --> DASH
    DASH --> SEARCH["Quick employee search"]
```

**Terminated employees** are excluded from headcount, department headcount, average salary, and manager suggestions. Hiring trend and historical detail can still include them.

## 10. Business rules

| ID | Rule | Outcome |
|---|---:|---|
| BR-01 | Employee code must be unique | Duplicate codes are rejected |
| BR-02 | Employee e-mail must be unique, ignoring case | Duplicate e-mails are rejected |
| BR-03 | Department code must be unique | Duplicate department codes are rejected |
| BR-04 | Employee must belong to a department | Department is required |
| BR-05 | Employee cannot manage themselves | Save is rejected |
| BR-06 | New employees require valid hire, salary, status, name, title, and code data | Validation feedback is shown |
| BR-07 | Terminated employees do not appear in active manager selections | Search excludes them |
| BR-08 | Deleting a department requires zero assigned employees | Department remains while in use |
| BR-09 | Deleting an employee clears direct reports' manager fields | Organization hierarchy remains valid |
| BR-10 | CSV valid and duplicate records are rechecked in the batch and database | Duplicate lines are reported |
| BR-11 | Dashboard active headcount includes active and on-leave employees | Terminated employees are excluded |
| BR-12 | Concurrent edits must not silently overwrite a newer version | Stale update is reported |

## 11. Search and export behavior

The employee list is a live operational view rather than a static report:

- Filters are translated into database predicates.
- Sorting is limited to approved fields.
- Paging is stable through an employee ID tie-breaker.
- Search and filtering do not expose invalid sort fields.
- Export actions cover the current table view and support CSV, Excel, and PDF formats.

```mermaid
flowchart TD
    A["Open employee list"] --> B["Search / filter / sort"]
    B --> C{"Action"}
    C -->|Browse| D["Paged table"]
    C -->|Export| E["Choose CSV, Excel, or PDF"]
    C -->|Create| F["Employee dialog"]
    C -->|Open| G["Employee details"]
    C -->|Edit| F
```

## 12. Localization

The application supports English, French, and German. User-visible business and validation messages are localized through resource bundles, while the selected locale applies throughout the Faces lifecycle.

The browser preference initializes the locale for a new view, and a session-level locale menu allows switching languages. The currency format for the average salary is locale-aware, while salaries are stored in EUR for display.

## 13. Exceptions and recovery

| Situation | Business-facing behavior |
|---|---|
| Expired or lost view | Expired-view or flow guidance and a safe navigation option |
| Duplicate email or code | Localized business error; no save |
| Invalid employee or department | Field-level validation messages |
| Concurrent stale update | Stale update message with a prompt to review and retry |
| Unknown employee or department | 404 or not-found view |
| Invalid protected-view access | Forbidden view |
| Unexpected server failure | 500 error page with a reference id |

## 14. Success measures

The demo should be considered successful when it provides:

- Accurate employee, department, and hierarchy records.
- Fast filtering and paging for a large employee table.
- Clear, line-specific CSV import feedback.
- Consistent validation across screen, import, and persistence operations.
- Reliable export and dashboard views.
- A new-hire process that can be reviewed before saving.
- Localized, accessible navigation for English, French, and German users.

Recommended operational measures for a production implementation include:

- Employee record accuracy.
- Duplicate and stale update rejection rates.
- CSV first-pass import success rate.
- Average time to onboard a new hire.
- Table response time at expected volume.
- Export completion rate.
- Unauthorized access attempts and audit coverage.

## 15. Scope boundaries

### Included

- Employee and department CRUD.
- Employment status and line managers.
- Dashboard statistics and charts.
- New-hire flow.
- CSV import.
- CSV, Excel, and PDF export.
- English, French, and German UI.
- HTTP-level integration coverage.

### Not included

- Payroll calculation or bank details.
- Recruitment or applicant tracking.
- Benefits and leave administration.
- Performance management.
- HR document storage.
- Authentication and role-based authorization.
- Audit history and legal retention.
- Approval workflows and multi-user organizational policies.

These areas require explicit domain requirements before expansion because they introduce privacy, compliance, approval, and security obligations.
