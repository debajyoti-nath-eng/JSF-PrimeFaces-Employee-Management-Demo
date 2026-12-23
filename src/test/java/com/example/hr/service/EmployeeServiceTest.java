package com.example.hr.service;

import com.example.hr.TestDatabase;
import com.example.hr.model.Department;
import com.example.hr.model.Employee;
import com.example.hr.model.EmployeeStatus;
import com.example.hr.persistence.DataSeeder;
import jakarta.persistence.EntityManagerFactory;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmployeeServiceTest {

    private EntityManagerFactory emf;
    private EmployeeService service;
    private DepartmentService departments;

    @BeforeEach
    void setUp() {
        emf = TestDatabase.seeded();
        service = new EmployeeService(emf);
        departments = new DepartmentService(emf);
    }

    @AfterEach
    void tearDown() {
        emf.close();
    }

    @Test
    void pagesThroughAllEmployees() {
        assertEquals(DataSeeder.EMPLOYEES, service.count(EmployeeFilter.NONE));
        List<Employee> first = service.search(EmployeeFilter.NONE, List.of(), 0, 10);
        List<Employee> last = service.search(EmployeeFilter.NONE, List.of(), 60, 10);
        assertEquals(10, first.size());
        assertEquals(DataSeeder.EMPLOYEES - 60, last.size());
        assertEquals("E-1001", first.getFirst().getCode());
    }

    @Test
    void sortsByOneOrMoreColumns() {
        List<Employee> bySalary = service.search(EmployeeFilter.NONE, List.of(new SortOrder("salary", false)), 0, 100);
        assertTrue(isSorted(bySalary, Comparator.comparing(Employee::getSalary).reversed()));

        List<Employee> byDepartmentThenName = service.search(EmployeeFilter.NONE,
                List.of(new SortOrder("department.name", true), new SortOrder("lastName", true)), 0, 100);
        assertTrue(isSorted(byDepartmentThenName,
                Comparator.comparing((Employee e) -> e.getDepartment().getName()).thenComparing(Employee::getLastName)));
    }

    @Test
    void ignoresUnknownSortFields() {
        List<Employee> rows = service.search(EmployeeFilter.NONE, List.of(new SortOrder("password; drop table", true)), 0, 5);
        assertEquals(5, rows.size());
    }

    @Test
    void filtersByTextDepartmentStatusAndJobTitle() {
        Department eng = departments.findAll().stream().filter(d -> d.getCode().equals("ENG")).findFirst().orElseThrow();
        EmployeeFilter engineering = new EmployeeFilter(null, null, null, eng.getId(), null);
        assertTrue(service.search(engineering, List.of(), 0, 100).stream()
                .allMatch(e -> e.getDepartment().equals(eng)));

        EmployeeFilter onLeave = new EmployeeFilter(null, null, null, null, EmployeeStatus.ON_LEAVE);
        assertEquals(service.countByStatus().get(EmployeeStatus.ON_LEAVE), service.count(onLeave));

        EmployeeFilter text = new EmployeeFilter("E-1001", null, null, null, null);
        assertEquals(1, service.count(text));

        EmployeeFilter fullName = new EmployeeFilter(null, "olivia smith", null, null, null);
        assertEquals("Olivia Smith", service.search(fullName, List.of(), 0, 1).getFirst().getFullName());

        EmployeeFilter title = new EmployeeFilter(null, null, "ENGINEER", null, null);
        assertTrue(service.search(title, List.of(), 0, 100).stream()
                .allMatch(e -> e.getJobTitle().toLowerCase().contains("engineer")));
    }

    @Test
    void likeWildcardsInTheSearchTextAreLiteral() {
        assertEquals(0, service.count(new EmployeeFilter("%", null, null, null, null)));
        assertEquals(0, service.count(new EmployeeFilter("_", null, null, null, null)));
    }

    @Test
    void createsUpdatesAndDeletes() {
        Employee e = newEmployee("ada.lovelace@example.com");
        Employee saved = service.save(e);
        assertNotNull(saved.getId());
        assertEquals(DataSeeder.EMPLOYEES + 1, service.count(EmployeeFilter.NONE));

        saved.setJobTitle("Principal Engineer");
        Employee updated = service.save(saved);
        assertEquals("Principal Engineer", service.get(updated.getId()).getJobTitle());
        assertEquals(1, updated.getVersion());

        service.delete(updated.getId());
        assertTrue(service.findById(updated.getId()).isEmpty());
        assertThrows(NotFoundException.class, () -> service.get(updated.getId()));
    }

    @Test
    void rejectsDuplicateEmailCodeAndSelfManagement() {
        String taken = service.get(1L).getEmail();
        BusinessException email = assertThrows(BusinessException.class, () -> service.save(newEmployee(taken.toUpperCase())));
        assertEquals("employee.email.duplicate", email.getMessageKey());

        Employee sameCode = newEmployee("someone@example.com");
        sameCode.setCode("E-1001");
        assertEquals("employee.code.duplicate",
                assertThrows(BusinessException.class, () -> service.save(sameCode)).getMessageKey());

        Employee self = service.get(10L);
        self.setManager(self);
        assertEquals("employee.manager.self",
                assertThrows(BusinessException.class, () -> service.save(self)).getMessageKey());
    }

    @Test
    void reportsConcurrentChangesAsStale() {
        Employee first = service.get(5L);
        Employee second = service.get(5L);
        first.setJobTitle("Changed first");
        service.save(first);
        second.setJobTitle("Changed second");
        assertEquals("employee.stale", assertThrows(BusinessException.class, () -> service.save(second)).getMessageKey());
    }

    @Test
    void beanValidationRunsBeforeInsert() {
        Employee invalid = newEmployee("not-an-address");
        assertThrows(ConstraintViolationException.class, () -> service.save(invalid));
    }

    @Test
    void deletingAManagerClearsTheirReports() {
        long reports = service.search(EmployeeFilter.NONE, List.of(), 0, 100).stream()
                .filter(e -> e.getManager() != null && e.getManager().getId() == 1L).count();
        assertTrue(reports > 0);
        service.delete(1L);
        assertTrue(service.search(EmployeeFilter.NONE, List.of(), 0, 100).stream()
                .noneMatch(e -> e.getManager() != null && e.getManager().getId() == 1L));
    }

    @Test
    void completesNamesWithoutTerminatedEmployeesOrTheExcludedOne() {
        List<Employee> suggestions = service.complete("oli", 10, 1L);
        assertFalse(suggestions.isEmpty());
        assertTrue(suggestions.stream().noneMatch(e -> e.getId() == 1L));
        assertTrue(suggestions.stream().noneMatch(e -> e.getStatus() == EmployeeStatus.TERMINATED));
    }

    @Test
    void computesDashboardFigures() {
        Map<EmployeeStatus, Long> byStatus = service.countByStatus();
        assertEquals(3, byStatus.size());
        assertEquals(DataSeeder.EMPLOYEES, byStatus.values().stream().mapToLong(Long::longValue).sum());

        Map<Integer, Long> hires = service.hiresPerYear();
        assertEquals(DataSeeder.EMPLOYEES, hires.values().stream().mapToLong(Long::longValue).sum());
        assertTrue(hires.keySet().stream().allMatch(y -> y >= 2015 && y <= LocalDate.now().getYear()));

        assertTrue(service.averageSalary().compareTo(BigDecimal.valueOf(40000)) > 0);
        List<Employee> recent = service.recentHires(5);
        assertEquals(5, recent.size());
        assertTrue(isSorted(recent, Comparator.comparing(Employee::getHireDate).reversed()));
        assertEquals("E-%04d".formatted(1001 + DataSeeder.EMPLOYEES), service.nextCode());
    }

    private Employee newEmployee(String email) {
        Employee e = new Employee();
        e.setCode(service.nextCode());
        e.setFirstName("Ada");
        e.setLastName("Lovelace");
        e.setEmail(email);
        e.setJobTitle("Software Engineer");
        e.setHireDate(LocalDate.of(2024, 3, 1));
        e.setSalary(new BigDecimal("85000.00"));
        e.setDepartment(departments.findAll().getFirst());
        return e;
    }

    private static <T> boolean isSorted(List<T> list, Comparator<T> comparator) {
        for (int i = 1; i < list.size(); i++) {
            if (comparator.compare(list.get(i - 1), list.get(i)) > 0) {
                return false;
            }
        }
        return true;
    }
}
