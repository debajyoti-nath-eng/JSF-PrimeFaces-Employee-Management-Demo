package com.example.hr.model;

import com.example.hr.model.constraint.EmployeeCodeValidator;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmployeeValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void init() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    static Employee valid() {
        Employee e = new Employee();
        e.setCode("E-1234");
        e.setFirstName("Ada");
        e.setLastName("Lovelace");
        e.setEmail("ada@example.com");
        e.setJobTitle("Engineer");
        e.setHireDate(LocalDate.of(2024, 1, 2));
        e.setSalary(new BigDecimal("50000"));
        e.setDepartment(new Department("ENG", "Engineering", null));
        return e;
    }

    private static Set<String> invalidProperties(Employee e) {
        return validator.validate(e).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    void aCompleteEmployeeIsValid() {
        assertTrue(validator.validate(valid()).isEmpty());
    }

    @Test
    void reportsEachBrokenConstraint() {
        Employee e = valid();
        e.setCode("1234");
        e.setEmail("nope");
        e.setPhone("call me");
        e.setHireDate(LocalDate.now().plusDays(1));
        e.setSalary(new BigDecimal("5"));
        e.setFirstName(" ");
        e.setDepartment(null);
        assertEquals(Set.of("code", "email", "phone", "hireDate", "salary", "firstName", "department"), invalidProperties(e));
    }

    @Test
    void customConstraintMessagesAreTranslated() {
        Employee e = valid();
        e.setCode("X");
        assertEquals("muss die Form E-1234 haben", messageIn(Locale.GERMAN, e));
        assertEquals("doit être de la forme E-1234", messageIn(Locale.FRENCH, e));
        assertEquals("must look like E-1234", messageIn(Locale.ENGLISH, e));
    }

    /** Hibernate Validator takes its default locale when the factory is built (Faces passes the view's locale). */
    private static String messageIn(Locale locale, Employee e) {
        Locale saved = Locale.getDefault();
        Locale.setDefault(locale);
        try (ValidatorFactory f = Validation.buildDefaultValidatorFactory()) {
            ConstraintViolation<Employee> v = f.getValidator().validate(e).iterator().next();
            return v.getMessage();
        } finally {
            Locale.setDefault(saved);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"E-0001", "E-9999"})
    void acceptsCodes(String code) {
        assertTrue(new EmployeeCodeValidator().isValid(code, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"E-1", "e-1234", "E-12345", "E1234", ""})
    void rejectsCodes(String code) {
        assertFalse(new EmployeeCodeValidator().isValid(code, null));
    }

    @Test
    void emptyPhoneIsAllowed() {
        Employee e = valid();
        e.setPhone("");
        assertTrue(invalidProperties(e).isEmpty());
        e.setPhone("+44 (20) 7946-0100");
        assertTrue(invalidProperties(e).isEmpty());
    }

    @Test
    void departmentCodeMustBeCapitals() {
        assertFalse(validator.validate(new Department("eng", "Engineering", null)).isEmpty());
        assertTrue(validator.validate(new Department("ENG", "Engineering", null)).isEmpty());
    }

    @Test
    void equalityIsById() {
        Employee a = valid();
        Employee b = valid();
        assertFalse(a.equals(b));
        a.setId(1L);
        b.setId(1L);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals("Ada Lovelace", a.getFullName());
        assertEquals("success", EmployeeStatus.ACTIVE.getSeverity());
        assertEquals("status.ON_LEAVE", EmployeeStatus.ON_LEAVE.getMessageKey());
    }
}
