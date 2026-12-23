package com.example.hr.persistence;

import com.example.hr.model.Department;
import com.example.hr.model.Employee;
import com.example.hr.model.EmployeeStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Initialized;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads sample departments and employees when the application starts (a CDI observer of the application
 * scope's {@code @Initialized} event) if the database has no departments yet.
 */
@ApplicationScoped
public class DataSeeder {

    private static final Logger LOG = LoggerFactory.getLogger(DataSeeder.class);

    private static final String[] FIRST = {"Olivia", "Liam", "Emma", "Noah", "Ava", "Elijah", "Sophia", "Lucas",
        "Isabella", "Mateo", "Mia", "Levi", "Amelia", "Ethan", "Harper", "Aarav", "Chloé", "Lukas", "Ananya",
        "Hiro", "Fatima", "Diego", "Ingrid", "Kwame", "Priya", "Jonas", "Zoe", "Omar", "Elena", "Ravi"};
    private static final String[] LAST = {"Smith", "Garcia", "Müller", "Rossi", "Dubois", "Kowalski", "Nguyen",
        "Patel", "Kim", "Silva", "Johansson", "Okafor", "Tanaka", "Novak", "Haddad", "Fischer", "Moreau",
        "Brown", "Lopez", "Singh"};
    private static final String[][] TITLES = {
        {"Software Engineer", "Senior Software Engineer", "QA Engineer", "Engineering Manager"},
        {"Account Executive", "Sales Analyst", "Sales Manager"},
        {"Marketing Specialist", "Content Writer", "Marketing Manager"},
        {"HR Generalist", "Recruiter", "HR Manager"},
        {"Accountant", "Financial Analyst", "Finance Manager"},
        {"Support Engineer", "Customer Success Specialist", "Support Lead"}};
    private static final int[] BASE_SALARY = {72000, 58000, 54000, 50000, 62000, 46000};

    /** Number of sample employees. */
    public static final int EMPLOYEES = 64;

    void onStart(@Observes @Initialized(ApplicationScoped.class) Object event, EntityManagerFactory emf) {
        seed(emf);
    }

    /**
     * Loads the sample data if there are no departments.
     *
     * @param emf the factory to use
     * @return {@code true} if data was loaded
     */
    public static boolean seed(EntityManagerFactory emf) {
        return emf.callInTransaction(em -> {
            long existing = em.createQuery("select count(d) from Department d", Long.class).getSingleResult();
            if (existing > 0) {
                return false;
            }
            List<Department> departments = List.of(
                    new Department("ENG", "Engineering", "Berlin"),
                    new Department("SAL", "Sales", "London"),
                    new Department("MKT", "Marketing", "Paris"),
                    new Department("HR", "Human Resources", "London"),
                    new Department("FIN", "Finance", "Zurich"),
                    new Department("SUP", "Customer Support", "Lisbon"));
            departments.forEach(em::persist);
            createEmployees(em, departments);
            LOG.info("Loaded {} departments and {} employees", departments.size(), EMPLOYEES);
            return true;
        });
    }

    private static void createEmployees(EntityManager em, List<Department> departments) {
        List<Employee> managers = new ArrayList<>();
        for (int i = 0; i < EMPLOYEES; i++) {
            int d = i % departments.size();
            Employee e = new Employee();
            e.setCode("E-%04d".formatted(1001 + i));
            e.setFirstName(FIRST[i % FIRST.length]);
            e.setLastName(LAST[(i * 3 + i / FIRST.length) % LAST.length]);
            e.setEmail((e.getFirstName() + "." + e.getLastName() + (i >= FIRST.length ? i : ""))
                    .toLowerCase().replace("ü", "ue").replace("é", "e") + "@example.com");
            e.setPhone("+44 20 7946 %04d".formatted(100 + i * 13));
            // the first employee of each department is its manager (the last title); the others get the rest
            String[] titles = TITLES[d];
            e.setJobTitle(i < departments.size() ? titles[titles.length - 1] : titles[(i / departments.size()) % (titles.length - 1)]);
            LocalDate hired = LocalDate.of(2016 + (i * 5) % 11, 1 + (i * 7) % 12, 1 + (i * 11) % 28);
            e.setHireDate(hired.isAfter(LocalDate.now()) ? hired.minusYears(1) : hired);
            e.setSalary(BigDecimal.valueOf(BASE_SALARY[d] + (i * 1373L) % 38000).setScale(2));
            e.setStatus(i % 13 == 7 ? EmployeeStatus.ON_LEAVE
                    : i % 17 == 11 ? EmployeeStatus.TERMINATED : EmployeeStatus.ACTIVE);
            e.setDepartment(departments.get(d));
            if (i < departments.size()) {
                managers.add(e);
            } else {
                e.setManager(managers.get(d));
            }
            em.persist(e);
        }
    }
}
