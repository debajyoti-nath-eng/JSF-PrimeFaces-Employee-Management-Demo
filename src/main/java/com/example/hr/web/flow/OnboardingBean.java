package com.example.hr.web.flow;

import com.example.hr.model.Department;
import com.example.hr.model.Employee;
import com.example.hr.model.EmployeeStatus;
import com.example.hr.service.BusinessException;
import com.example.hr.service.DepartmentService;
import com.example.hr.service.EmployeeService;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.flow.FlowScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.omnifaces.util.Messages;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * {@code @FlowScoped("onboarding")}: the three-step "new hire" wizard is a Faces Flow
 * ({@code /onboarding/onboarding-flow.xml}). This bean is created when the user enters the flow, shared by all
 * its pages, and destroyed when the flow returns (or the user leaves it), so a half-finished draft never leaks
 * into the rest of the session.
 */
@Named
@FlowScoped("onboarding")
public class OnboardingBean implements Serializable {

    @Inject
    private EmployeeService employees;

    @Inject
    private DepartmentService departmentService;

    private Employee draft;
    private List<Department> departments;

    @PostConstruct
    void start() {
        draft = new Employee();
        draft.setCode(employees.nextCode());
        draft.setHireDate(LocalDate.now());
        draft.setStatus(EmployeeStatus.ACTIVE);
        departments = departmentService.findAll();
    }

    /**
     * Last step: saves the new employee and leaves the flow through its return node {@code done}
     * (back to the employee list, with a flash message).
     */
    public String finish() {
        try {
            employees.save(draft);
        } catch (BusinessException e) {
            Messages.addGlobalError(e.getMessageKey(), e.getParams());
            return null;
        }
        FacesContext.getCurrentInstance().getExternalContext().getFlash().setKeepMessages(true);
        Messages.addGlobalInfo("employee.created", draft.getFullName());
        return "done";
    }

    /** Suggestions for the manager field of step 2. */
    public List<Employee> completeManager(String query) {
        return employees.complete(query, 10, null);
    }

    public Employee getDraft() {
        return draft;
    }

    public List<Department> getDepartments() {
        return departments;
    }

    public EmployeeStatus[] getStatuses() {
        return EmployeeStatus.values();
    }
}
