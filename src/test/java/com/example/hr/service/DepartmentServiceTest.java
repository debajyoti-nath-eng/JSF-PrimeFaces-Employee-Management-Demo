package com.example.hr.service;

import com.example.hr.TestDatabase;
import com.example.hr.model.Department;
import com.example.hr.persistence.DataSeeder;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DepartmentServiceTest {

    private EntityManagerFactory emf;
    private DepartmentService service;

    @BeforeEach
    void setUp() {
        emf = TestDatabase.seeded();
        service = new DepartmentService(emf);
    }

    @AfterEach
    void tearDown() {
        emf.close();
    }

    @Test
    void listsDepartmentsByName() {
        List<Department> all = service.findAll();
        assertEquals(6, all.size());
        assertEquals("Customer Support", all.getFirst().getName());
        assertTrue(service.findById(all.getFirst().getId()).isPresent());
        assertTrue(service.findById(null).isEmpty());
    }

    @Test
    void createsAndDeletesAnEmptyDepartment() {
        Department ops = service.create(new Department("OPS", "Operations", "Dublin"));
        assertEquals(7, service.findAll().size());
        DepartmentStat stat = service.statistics().stream().filter(s -> s.code().equals("OPS")).findFirst().orElseThrow();
        assertEquals(0, stat.headcount());
        assertNull(stat.averageSalary());
        service.delete(ops.getId());
        assertEquals(6, service.findAll().size());
    }

    @Test
    void refusesDuplicateCodesAndDepartmentsInUse() {
        assertEquals("department.code.duplicate", assertThrows(BusinessException.class,
                () -> service.create(new Department("ENG", "Engineering 2", null))).getMessageKey());
        Long eng = service.findAll().stream().filter(d -> d.getCode().equals("ENG")).findFirst().orElseThrow().getId();
        assertEquals("department.inUse", assertThrows(BusinessException.class, () -> service.delete(eng)).getMessageKey());
        assertThrows(NotFoundException.class, () -> service.delete(9999L));
    }

    @Test
    void statisticsLeaveOutTerminatedEmployees() {
        long headcount = service.statistics().stream().mapToLong(DepartmentStat::headcount).sum();
        long terminated = new EmployeeService(emf).countByStatus().get(com.example.hr.model.EmployeeStatus.TERMINATED);
        assertEquals(DataSeeder.EMPLOYEES - terminated, headcount);
    }
}
