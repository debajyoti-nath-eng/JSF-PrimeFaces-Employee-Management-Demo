package com.example.hr.service;

import com.example.hr.model.Department;
import com.example.hr.model.EmployeeStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManagerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/** Departments: list, find, create, delete, statistics. */
@ApplicationScoped
public class DepartmentService {

    private EntityManagerFactory emf;

    /** For the CDI proxy. */
    protected DepartmentService() {
    }

    @Inject
    public DepartmentService(EntityManagerFactory emf) {
        this.emf = emf;
    }

    /** @return all departments by name */
    public List<Department> findAll() {
        return emf.callInTransaction(em ->
                em.createQuery("select d from Department d order by d.name", Department.class).getResultList());
    }

    /** @return the department, if it exists */
    public Optional<Department> findById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(emf.callInTransaction(em -> em.find(Department.class, id)));
    }

    /**
     * Creates a department.
     *
     * @throws BusinessException {@code department.code.duplicate} if the code is taken
     */
    public Department create(Department department) {
        return emf.callInTransaction(em -> {
            long same = em.createQuery("select count(d) from Department d where d.code = :code", Long.class)
                    .setParameter("code", department.getCode()).getSingleResult();
            if (same > 0) {
                throw new BusinessException("department.code.duplicate", department.getCode());
            }
            em.persist(department);
            return department;
        });
    }

    /**
     * Deletes a department that has no employees.
     *
     * @throws BusinessException {@code department.inUse} if employees still belong to it
     */
    public void delete(Long id) {
        emf.runInTransaction(em -> {
            Department d = em.find(Department.class, id);
            if (d == null) {
                throw new NotFoundException("Department", id);
            }
            long employees = em.createQuery("select count(e) from Employee e where e.department = :d", Long.class)
                    .setParameter("d", d).getSingleResult();
            if (employees > 0) {
                throw new BusinessException("department.inUse", d.getName(), employees);
            }
            em.remove(d);
        });
    }

    /** @return headcount and average salary per department (terminated employees are left out), by name */
    public List<DepartmentStat> statistics() {
        return emf.callInTransaction(em -> em.createQuery("""
                        select d.id, d.code, d.name, count(e), avg(e.salary)
                        from Department d left join Employee e on e.department = d and e.status <> :terminated
                        group by d.id, d.code, d.name
                        order by d.name""", Object[].class)
                .setParameter("terminated", EmployeeStatus.TERMINATED)
                .getResultList().stream()
                .map(r -> new DepartmentStat((Long) r[0], (String) r[1], (String) r[2], (Long) r[3],
                        r[4] == null ? null : BigDecimal.valueOf(((Number) r[4]).doubleValue())
                                .setScale(2, RoundingMode.HALF_UP)))
                .toList());
    }
}
