package com.example.hr.service;

import com.example.hr.model.EmployeeStatus;

/**
 * Filter criteria for the employee table; {@code null} means "no restriction".
 *
 * @param text         matched (case-insensitively) against code, first name, last name and e-mail
 * @param name         matched against first and last name
 * @param jobTitle     matched against the job title
 * @param departmentId the department
 * @param status       the status
 */
public record EmployeeFilter(String text, String name, String jobTitle, Long departmentId, EmployeeStatus status) {

    /** No restriction at all. */
    public static final EmployeeFilter NONE = new EmployeeFilter(null, null, null, null, null);
}
