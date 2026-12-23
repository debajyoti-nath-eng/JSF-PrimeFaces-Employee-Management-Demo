package com.example.hr.service;

import java.math.BigDecimal;

/**
 * Headcount and average salary of a department (dashboard and departments page).
 *
 * @param departmentId  the department id
 * @param code          the department code
 * @param name          the department name
 * @param headcount     number of employees that are not terminated
 * @param averageSalary average salary of those employees, or {@code null}
 */
public record DepartmentStat(Long departmentId, String code, String name, long headcount, BigDecimal averageSalary) {
}
