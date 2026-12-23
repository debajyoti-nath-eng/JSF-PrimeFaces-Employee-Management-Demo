package com.example.hr.persistence;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/**
 * Makes the Bean Validation {@link Validator} injectable. A full Jakarta EE server provides this bean itself;
 * on a servlet container with Weld we produce it from the default {@link ValidatorFactory}.
 */
@ApplicationScoped
public class ValidationProducer {

    @Produces
    @ApplicationScoped
    ValidatorFactory validatorFactory() {
        return Validation.buildDefaultValidatorFactory();
    }

    @Produces
    @ApplicationScoped
    Validator validator(ValidatorFactory factory) {
        return factory.getValidator();
    }

    void close(@Disposes ValidatorFactory factory) {
        factory.close();
    }
}
