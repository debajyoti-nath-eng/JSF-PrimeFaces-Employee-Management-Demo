package com.example.hr.model.constraint;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

/** Checks {@link EmployeeCode}: {@code null} is valid here (use {@code @NotNull} for that). */
public class EmployeeCodeValidator implements ConstraintValidator<EmployeeCode, String> {

    private static final Pattern CODE = Pattern.compile("E-\\d{4}");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || CODE.matcher(value).matches();
    }
}
