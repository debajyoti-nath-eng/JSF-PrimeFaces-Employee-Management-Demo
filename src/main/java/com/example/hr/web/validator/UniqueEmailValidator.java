package com.example.hr.web.validator;

import com.example.hr.service.EmployeeService;
import com.example.hr.web.faces.Bundles;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.validator.FacesValidator;
import jakarta.faces.validator.Validator;
import jakarta.faces.validator.ValidatorException;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

/**
 * Custom Faces validator: the e-mail address must not belong to another employee. Used with
 * {@code <f:validator validatorId="uniqueEmail"/>}; the id of the employee being edited is passed with
 * {@code <f:attribute name="employeeId" value="..."/>} so that saving an unchanged address is allowed.
 * It runs after the Bean Validation checks ({@code @Email}) have passed the value through conversion.
 */
@Dependent // a bean-defining annotation: beans.xml uses bean-discovery-mode="annotated"
@FacesValidator(value = "uniqueEmail", managed = true)
public class UniqueEmailValidator implements Validator<String> {

    @Inject
    private EmployeeService employees;

    @Override
    public void validate(FacesContext context, UIComponent component, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        Object id = component.getAttributes().get("employeeId");
        Long employeeId = id instanceof Number n ? n.longValue() : null;
        if (employees.emailTaken(value, employeeId)) {
            throw new ValidatorException(new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    Bundles.text("employee.email.duplicate", value), null));
        }
    }
}
