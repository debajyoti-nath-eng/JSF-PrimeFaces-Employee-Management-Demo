package com.example.hr.model.constraint;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Custom Bean Validation constraint: a staff number is {@code E-} followed by four digits, for example
 * {@code E-1042}. The message comes from {@code ValidationMessages*.properties}, so it is translated.
 */
@Documented
@Constraint(validatedBy = EmployeeCodeValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface EmployeeCode {

    String message() default "{hr.employee.code.invalid}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
