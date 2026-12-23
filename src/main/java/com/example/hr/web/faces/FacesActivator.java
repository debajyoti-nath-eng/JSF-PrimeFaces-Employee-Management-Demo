package com.example.hr.web.faces;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.faces.annotation.FacesConfig;

/**
 * Turns on the CDI integration of Jakarta Faces: EL resolves {@code @Named} beans, and converters, validators
 * and other Faces artifacts marked {@code managed = true} are CDI beans that can use {@code @Inject}.
 */
@FacesConfig
@ApplicationScoped
public class FacesActivator {
}
