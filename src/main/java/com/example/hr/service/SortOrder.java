package com.example.hr.service;

/**
 * One sort criterion.
 *
 * @param field     an employee property: {@code code}, {@code lastName}, {@code email}, {@code jobTitle},
 *                  {@code hireDate}, {@code salary}, {@code status} or {@code department.name}
 * @param ascending the direction
 */
public record SortOrder(String field, boolean ascending) {
}
