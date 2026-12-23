package com.example.hr.web.converter;

import com.example.hr.model.Employee;
import com.example.hr.service.EmployeeService;
import com.example.hr.web.faces.Bundles;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.convert.FacesConverter;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

/**
 * Converter between an {@link Employee} and its id, used by name ({@code converter="employeeConverter"}) on the
 * manager {@code p:autoComplete}.
 */
@Dependent // a bean-defining annotation: beans.xml uses bean-discovery-mode="annotated"
@FacesConverter(value = "employeeConverter", managed = true)
public class EmployeeConverter implements Converter<Employee> {

    @Inject
    private EmployeeService employees;

    @Override
    public Employee getAsObject(FacesContext context, UIComponent component, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return employees.findById(Long.valueOf(value)).orElseThrow(() -> new ConverterException(message()));
        } catch (NumberFormatException e) {
            throw new ConverterException(message(), e);
        }
    }

    @Override
    public String getAsString(FacesContext context, UIComponent component, Employee value) {
        return value == null || value.getId() == null ? "" : value.getId().toString();
    }

    private static FacesMessage message() {
        return new FacesMessage(FacesMessage.SEVERITY_ERROR, Bundles.text("converter.employee"), null);
    }
}
