package com.example.hr.web.converter;

import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.FacesConverter;

/**
 * A String-to-String converter that normalises what the user typed: trims it, collapses runs of spaces and
 * replaces dots and slashes with spaces, so {@code "+44.20.7946/0100"} is stored as {@code "+44 20 7946 0100"}.
 * Bean Validation ({@code @Pattern} on {@code Employee.phone}) then checks the converted value.
 */
@FacesConverter("phoneNumberConverter")
public class PhoneNumberConverter implements Converter<String> {

    @Override
    public String getAsObject(FacesContext context, UIComponent component, String value) {
        return normalize(value);
    }

    @Override
    public String getAsString(FacesContext context, UIComponent component, String value) {
        return value == null ? "" : value;
    }

    /** @return the normalised number, or {@code null} for blank input */
    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().replaceAll("[./]", " ").replaceAll("\\s+", " ");
    }
}
