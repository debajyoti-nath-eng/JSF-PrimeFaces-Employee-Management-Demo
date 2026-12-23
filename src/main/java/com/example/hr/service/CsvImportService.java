package com.example.hr.service;

import com.example.hr.model.Department;
import com.example.hr.model.Employee;
import com.example.hr.model.EmployeeStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Imports employees from a CSV file uploaded with {@code p:fileUpload}.
 *
 * <p>The first line is the header {@value #HEADER}. Fields are separated by commas and may not contain commas.
 * Each line is checked with Bean Validation and against existing data; valid lines are saved together, invalid
 * ones are reported with their line number.
 */
@ApplicationScoped
public class CsvImportService {

    /** The expected header line. */
    public static final String HEADER = "code,firstName,lastName,email,jobTitle,department,hireDate,salary,status";

    /** Maximum number of data lines in one file. */
    public static final int MAX_LINES = 500;

    private EmployeeService employees;
    private DepartmentService departments;
    private Validator validator;

    /** For the CDI proxy. */
    protected CsvImportService() {
    }

    @Inject
    public CsvImportService(EmployeeService employees, DepartmentService departments, Validator validator) {
        this.employees = employees;
        this.departments = departments;
        this.validator = validator;
    }

    /**
     * @param fileName the name shown in the result
     * @param in       the CSV content, UTF-8
     * @return what was imported and what was rejected
     * @throws IOException if the stream cannot be read
     */
    public ImportResult importCsv(String fileName, InputStream in) throws IOException {
        Map<String, Department> byCode = departments.findAll().stream()
                .collect(Collectors.toMap(Department::getCode, Function.identity()));
        List<Employee> valid = new ArrayList<>();
        List<ImportResult.RowError> errors = new ArrayList<>();
        Set<String> codes = new HashSet<>();
        Set<String> emails = new HashSet<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || !HEADER.equalsIgnoreCase(stripBom(header).trim())) {
                errors.add(new ImportResult.RowError(1, "Header must be: " + HEADER));
                return new ImportResult(fileName, 0, errors);
            }
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) {
                    continue;
                }
                if (lineNo - 1 > MAX_LINES) {
                    errors.add(new ImportResult.RowError(lineNo, "More than " + MAX_LINES + " lines; the rest was ignored"));
                    break;
                }
                try {
                    Employee e = parse(line, byCode);
                    String problem = check(e, codes, emails);
                    if (problem != null) {
                        errors.add(new ImportResult.RowError(lineNo, problem));
                    } else {
                        valid.add(e);
                    }
                } catch (IllegalArgumentException | DateTimeParseException ex) {
                    errors.add(new ImportResult.RowError(lineNo, ex.getMessage()));
                }
            }
        }
        if (!valid.isEmpty()) {
            employees.persistAll(valid);
        }
        return new ImportResult(fileName, valid.size(), errors);
    }

    private static String stripBom(String s) {
        return s.startsWith("\uFEFF") ? s.substring(1) : s;
    }

    static Employee parse(String line, Map<String, Department> departmentsByCode) {
        String[] f = line.split(",", -1);
        if (f.length != 9) {
            throw new IllegalArgumentException("Expected 9 fields but found " + f.length);
        }
        Employee e = new Employee();
        e.setCode(f[0].trim());
        e.setFirstName(f[1].trim());
        e.setLastName(f[2].trim());
        e.setEmail(f[3].trim());
        e.setJobTitle(f[4].trim());
        Department d = departmentsByCode.get(f[5].trim().toUpperCase(Locale.ROOT));
        if (d == null) {
            throw new IllegalArgumentException("Unknown department code '" + f[5].trim() + "'");
        }
        e.setDepartment(d);
        e.setHireDate(LocalDate.parse(f[6].trim()));
        try {
            e.setSalary(new BigDecimal(f[7].trim()));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Salary '" + f[7].trim() + "' is not a number", ex);
        }
        String status = f[8].trim();
        try {
            e.setStatus(status.isEmpty() ? EmployeeStatus.ACTIVE : EmployeeStatus.valueOf(status.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown status '" + status + "'", ex);
        }
        return e;
    }

    private String check(Employee e, Set<String> codes, Set<String> emails) {
        Set<ConstraintViolation<Employee>> violations = validator.validate(e);
        if (!violations.isEmpty()) {
            return violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining("; "));
        }
        String email = e.getEmail().toLowerCase(Locale.ROOT);
        if (!emails.add(email) || employees.emailTaken(email, null)) {
            return "E-mail " + e.getEmail() + " is already used";
        }
        if (!codes.add(e.getCode()) || employees.codeTaken(e.getCode())) {
            return "Code " + e.getCode() + " is already used";
        }
        return null;
    }
}
