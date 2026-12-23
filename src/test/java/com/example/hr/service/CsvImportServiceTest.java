package com.example.hr.service;

import com.example.hr.TestDatabase;
import com.example.hr.persistence.DataSeeder;
import jakarta.persistence.EntityManagerFactory;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvImportServiceTest {

    private EntityManagerFactory emf;
    private ValidatorFactory validation;
    private CsvImportService importer;
    private EmployeeService employees;

    @BeforeEach
    void setUp() {
        emf = TestDatabase.seeded();
        validation = Validation.buildDefaultValidatorFactory();
        employees = new EmployeeService(emf);
        importer = new CsvImportService(employees, new DepartmentService(emf), validation.getValidator());
    }

    @AfterEach
    void tearDown() {
        validation.close();
        emf.close();
    }

    private ImportResult run(String csv) throws IOException {
        return importer.importCsv("test.csv", new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void importsValidLinesAndReportsInvalidOnes() throws IOException {
        ImportResult result = run("""
                \uFEFFcode,firstName,lastName,email,jobTitle,department,hireDate,salary,status
                E-2001,Alan,Turing,alan.turing@example.com,Engineer,eng,2023-06-23,98000,ACTIVE

                E-2002,Bad,Email,not-an-email,Engineer,ENG,2023-06-23,98000,
                E-2003,No,Dept,no.dept@example.com,Engineer,XYZ,2023-06-23,98000,ACTIVE
                E-2004,Too,Few,fields@example.com
                E-2005,Bad,Date,bad.date@example.com,Engineer,ENG,23/06/2023,98000,ACTIVE
                E-2006,Bad,Salary,bad.salary@example.com,Engineer,ENG,2023-06-23,lots,ACTIVE
                E-2007,Bad,Status,bad.status@example.com,Engineer,ENG,2023-06-23,98000,RETIRED
                E-2001,Dup,Code,dup.code@example.com,Engineer,ENG,2023-06-23,98000,ACTIVE
                E-2008,Dup,Mail,ALAN.TURING@example.com,Engineer,ENG,2023-06-23,98000,ACTIVE
                E-2009,Grace,Hopper,grace.hopper@example.com,Rear Admiral,ENG,2024-01-01,99000,on_leave
                """);
        assertEquals(2, result.imported());
        assertEquals(List.of(4, 5, 6, 7, 8, 9, 10, 11), result.errors().stream().map(ImportResult.RowError::line).toList());
        assertTrue(result.errors().getFirst().message().startsWith("email:"));
        assertEquals(DataSeeder.EMPLOYEES + 2, employees.count(EmployeeFilter.NONE));
    }

    @Test
    void rejectsAWrongHeader() throws IOException {
        ImportResult result = run("name,email\nAda,ada@example.com\n");
        assertEquals(0, result.imported());
        assertEquals(1, result.errors().size());
        assertEquals(1, result.errors().getFirst().line());
    }
}
