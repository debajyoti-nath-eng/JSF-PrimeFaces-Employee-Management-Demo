package com.example.hr.web.converter;

import com.example.hr.model.Department;
import com.example.hr.service.DepartmentService;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.convert.FacesConverter;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import com.example.hr.web.faces.Bundles;

/**
 * Custom converter between a {@link Department} and its id. Because of {@code forClass} Faces uses it for every
 * input bound to a {@code Department} property, with no {@code converter} attribute needed. {@code managed = true}
 * makes it a CDI bean, so the service can be injected.
 */
@Dependent // a bean-defining annotation: beans.xml uses bean-discovery-mode="annotated"
@FacesConverter(forClass = Department.class, managed = true)
public class DepartmentConverter implements Converter<Department> {

    @Inject
    private DepartmentService departments;

    @Override
    public Department getAsObject(FacesContext context, UIComponent component, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return departments.findById(Long.valueOf(value))
                    .orElseThrow(() -> new ConverterException(message()));
        } catch (NumberFormatException e) {
            throw new ConverterException(message(), e);
        }
    }

    @Override
    public String getAsString(FacesContext context, UIComponent component, Department value) {
        return value == null || value.getId() == null ? "" : value.getId().toString();
    }

    private static FacesMessage message() {
        return new FacesMessage(FacesMessage.SEVERITY_ERROR, Bundles.text("converter.department"), null);
    }
}
