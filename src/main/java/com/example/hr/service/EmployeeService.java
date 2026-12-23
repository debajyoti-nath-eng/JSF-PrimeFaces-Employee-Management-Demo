package com.example.hr.service;

import com.example.hr.model.Department;
import com.example.hr.model.Employee;
import com.example.hr.model.EmployeeStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Employees: paged search with the Criteria API (for the lazy {@code p:dataTable}), CRUD, auto-complete and the
 * dashboard figures. Every method runs in its own resource-local transaction
 * ({@link EntityManagerFactory#callInTransaction}), and returns detached entities.
 */
@ApplicationScoped
public class EmployeeService {

    /** The properties the table may sort by. Anything else is ignored, so no user input reaches the query. */
    public static final Set<String> SORTABLE =
            Set.of("code", "firstName", "lastName", "email", "jobTitle", "hireDate", "salary", "status", "department.name");

    private EntityManagerFactory emf;

    /** For the CDI proxy. */
    protected EmployeeService() {
    }

    @Inject
    public EmployeeService(EntityManagerFactory emf) {
        this.emf = emf;
    }

    /**
     * One page of employees.
     *
     * @param filter   the filter, never {@code null}
     * @param sort     sort criteria in priority order; the id is always added last so paging is stable
     * @param first    index of the first row
     * @param pageSize maximum number of rows
     * @return the rows
     */
    public List<Employee> search(EmployeeFilter filter, List<SortOrder> sort, int first, int pageSize) {
        return emf.callInTransaction(em -> {
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<Employee> q = cb.createQuery(Employee.class);
            Root<Employee> e = q.from(Employee.class);
            Join<Employee, Department> d = e.join("department", JoinType.INNER);
            q.select(e).where(predicates(cb, e, d, filter));
            List<Order> orders = new ArrayList<>();
            for (SortOrder s : sort) {
                if (SORTABLE.contains(s.field())) {
                    Path<?> path = s.field().equals("department.name") ? d.get("name") : e.get(s.field());
                    orders.add(s.ascending() ? cb.asc(path) : cb.desc(path));
                }
            }
            orders.add(cb.asc(e.get("id")));
            q.orderBy(orders);
            return em.createQuery(q).setFirstResult(first).setMaxResults(pageSize).getResultList();
        });
    }

    /** @return the number of employees that match the filter */
    public int count(EmployeeFilter filter) {
        return emf.callInTransaction(em -> {
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<Long> q = cb.createQuery(Long.class);
            Root<Employee> e = q.from(Employee.class);
            Join<Employee, Department> d = e.join("department", JoinType.INNER);
            q.select(cb.count(e)).where(predicates(cb, e, d, filter));
            return em.createQuery(q).getSingleResult().intValue();
        });
    }

    private static Predicate[] predicates(CriteriaBuilder cb, Root<Employee> e, Join<Employee, Department> d,
                                          EmployeeFilter f) {
        List<Predicate> list = new ArrayList<>();
        if (notBlank(f.text())) {
            String like = like(f.text());
            list.add(cb.or(
                    cb.like(cb.lower(e.get("code")), like),
                    cb.like(cb.lower(e.get("firstName")), like),
                    cb.like(cb.lower(e.get("lastName")), like),
                    cb.like(cb.lower(e.get("email")), like)));
        }
        if (notBlank(f.name())) {
            Expression<String> full = cb.concat(cb.concat(cb.lower(e.get("firstName")), " "), cb.lower(e.get("lastName")));
            list.add(cb.like(full, like(f.name())));
        }
        if (notBlank(f.jobTitle())) {
            list.add(cb.like(cb.lower(e.get("jobTitle")), like(f.jobTitle())));
        }
        if (f.departmentId() != null) {
            list.add(cb.equal(d.get("id"), f.departmentId()));
        }
        if (f.status() != null) {
            list.add(cb.equal(e.get("status"), f.status()));
        }
        return list.toArray(Predicate[]::new);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    /** Builds a "contains" pattern and escapes the LIKE wildcards in the user's text. */
    private static String like(String text) {
        String escaped = text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    /** @return the employee, if it exists */
    public Optional<Employee> findById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(emf.callInTransaction(em -> em.find(Employee.class, id)));
    }

    /** @throws NotFoundException if there is no such employee */
    public Employee get(Long id) {
        return findById(id).orElseThrow(() -> new NotFoundException("Employee", id));
    }

    /**
     * @param email     an e-mail address
     * @param excludeId the employee being edited, or {@code null} for a new one
     * @return whether another employee already uses the address (case-insensitive)
     */
    public boolean emailTaken(String email, Long excludeId) {
        if (email == null) {
            return false;
        }
        return emf.callInTransaction(em -> em.createQuery("""
                        select count(e) from Employee e
                        where lower(e.email) = :email and (:id is null or e.id <> :id)""", Long.class)
                .setParameter("email", email.trim().toLowerCase(Locale.ROOT))
                .setParameter("id", excludeId)
                .getSingleResult() > 0);
    }

    /** @return whether an employee already has this staff number */
    public boolean codeTaken(String code) {
        return emf.callInTransaction(em -> em.createQuery("select count(e) from Employee e where e.code = :code", Long.class)
                .setParameter("code", code).getSingleResult() > 0);
    }

    /** @return the next free staff number, for example {@code E-1065} */
    public String nextCode() {
        return emf.callInTransaction(em -> {
            String max = em.createQuery("select max(e.code) from Employee e", String.class).getSingleResult();
            int next = max == null ? 1001 : Integer.parseInt(max.substring(2)) + 1;
            return "E-%04d".formatted(next);
        });
    }

    /**
     * Inserts a new employee or updates an existing one.
     *
     * @return the saved employee, with its id and new version
     * @throws BusinessException {@code employee.email.duplicate}, {@code employee.code.duplicate},
     *                           {@code employee.manager.self} or {@code employee.stale}
     */
    public Employee save(Employee employee) {
        if (emailTaken(employee.getEmail(), employee.getId())) {
            throw new BusinessException("employee.email.duplicate", employee.getEmail());
        }
        if (employee.getManager() != null && employee.getManager().equals(employee)) {
            throw new BusinessException("employee.manager.self");
        }
        if (employee.getId() == null && codeTaken(employee.getCode())) {
            throw new BusinessException("employee.code.duplicate", employee.getCode());
        }
        try {
            return emf.callInTransaction(em -> {
                if (employee.getId() == null) {
                    em.persist(employee);
                    return employee;
                }
                return em.merge(employee);
            });
        } catch (OptimisticLockException e) {
            throw new BusinessException("employee.stale", employee.getFullName());
        }
    }

    /** Deletes an employee; their reports lose their manager. */
    public void delete(Long id) {
        emf.runInTransaction(em -> {
            Employee e = em.find(Employee.class, id);
            if (e == null) {
                throw new NotFoundException("Employee", id);
            }
            em.createQuery("update Employee r set r.manager = null where r.manager = :e")
                    .setParameter("e", e).executeUpdate();
            em.remove(e);
        });
    }

    /**
     * Auto-complete suggestions.
     *
     * @param query     the text typed so far
     * @param limit     maximum number of suggestions
     * @param excludeId an employee to leave out (one cannot manage oneself), or {@code null}
     * @return matching employees that are not terminated, by last name
     */
    public List<Employee> complete(String query, int limit, Long excludeId) {
        EmployeeFilter filter = new EmployeeFilter(query, null, null, null, null);
        return emf.callInTransaction(em -> {
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<Employee> q = cb.createQuery(Employee.class);
            Root<Employee> e = q.from(Employee.class);
            Join<Employee, Department> d = e.join("department", JoinType.INNER);
            List<Predicate> where = new ArrayList<>(List.of(predicates(cb, e, d, filter)));
            where.add(cb.notEqual(e.get("status"), EmployeeStatus.TERMINATED));
            if (excludeId != null) {
                where.add(cb.notEqual(e.get("id"), excludeId));
            }
            q.select(e).where(where.toArray(Predicate[]::new)).orderBy(cb.asc(e.get("lastName")), cb.asc(e.get("id")));
            return em.createQuery(q).setMaxResults(limit).getResultList();
        });
    }

    /** @return the number of employees per status, every status present */
    public Map<EmployeeStatus, Long> countByStatus() {
        Map<EmployeeStatus, Long> counts = new EnumMap<>(EmployeeStatus.class);
        for (EmployeeStatus s : EmployeeStatus.values()) {
            counts.put(s, 0L);
        }
        emf.runInTransaction(em -> em.createQuery("select e.status, count(e) from Employee e group by e.status", Object[].class)
                .getResultList()
                .forEach(r -> counts.put((EmployeeStatus) r[0], (Long) r[1])));
        return counts;
    }

    /** @return the number of hires per calendar year, oldest first */
    public Map<Integer, Long> hiresPerYear() {
        Map<Integer, Long> hires = new TreeMap<>();
        emf.runInTransaction(em -> em.createQuery(
                        "select extract(year from e.hireDate), count(e) from Employee e group by extract(year from e.hireDate)",
                        Object[].class)
                .getResultList()
                .forEach(r -> hires.put(((Number) r[0]).intValue(), (Long) r[1])));
        return hires;
    }

    /** @return the average salary of employees that are not terminated, or zero */
    public BigDecimal averageSalary() {
        Double avg = emf.callInTransaction(em -> em.createQuery(
                        "select avg(e.salary) from Employee e where e.status <> :t", Double.class)
                .setParameter("t", EmployeeStatus.TERMINATED).getSingleResult());
        return avg == null ? BigDecimal.ZERO : BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP);
    }

    /** @return the {@code limit} most recent hires */
    public List<Employee> recentHires(int limit) {
        return emf.callInTransaction(em -> em.createQuery(
                        "select e from Employee e order by e.hireDate desc, e.id desc", Employee.class)
                .setMaxResults(limit).getResultList());
    }

    /** Used by the CSV import: persists all employees in one transaction. */
    void persistAll(List<Employee> employees) {
        emf.runInTransaction((EntityManager em) -> employees.forEach(em::persist));
    }
}
