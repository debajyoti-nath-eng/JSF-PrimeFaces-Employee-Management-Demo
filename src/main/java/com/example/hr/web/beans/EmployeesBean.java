package com.example.hr.web.beans;

import com.example.hr.model.Department;
import com.example.hr.model.Employee;
import com.example.hr.model.EmployeeStatus;
import com.example.hr.service.BusinessException;
import com.example.hr.service.DepartmentService;
import com.example.hr.service.EmployeeService;
import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.omnifaces.util.Messages;
import org.primefaces.event.SelectEvent;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * {@code @ViewScoped}: backs the employee list ({@code employees.xhtml}). The lazy model, the department list and
 * the employee being edited live as long as the user stays on the page, across all its AJAX requests (paging,
 * sorting, filtering, opening the dialog, saving).
 */
@Named
@ViewScoped
public class EmployeesBean implements Serializable {

    @Inject
    private EmployeeService employees;

    @Inject
    private DepartmentService departmentService;

    private EmployeeLazyDataModel model;
    private List<Department> departments;
    private Employee selected;

    @PostConstruct
    void init() {
        model = new EmployeeLazyDataModel(employees);
        departments = departmentService.findAll();
    }

    /** "New" button: an empty employee in the dialog, with the next staff number and today as hire date. */
    public void openNew() {
        selected = new Employee();
        selected.setCode(employees.nextCode());
        selected.setHireDate(LocalDate.now());
        selected.setStatus(EmployeeStatus.ACTIVE);
    }

    /** "Edit" button of a row: loads a fresh copy, so the dialog never edits the table's row object. */
    public void edit(Employee employee) {
        selected = employees.get(employee.getId());
    }

    /** Row double-click ({@code p:ajax event="rowDblselect"}). */
    public void onRowDoubleClick(SelectEvent<Employee> event) {
        edit(event.getObject());
    }

    /** Dialog "Save": the dialog closes only if this added no error (see {@code oncomplete} in the page). */
    public void save() {
        boolean isNew = selected.getId() == null;
        try {
            Employee saved = employees.save(selected);
            Messages.addGlobalInfo(isNew ? "employee.created" : "employee.updated", saved.getFullName());
            selected = null;
        } catch (BusinessException e) {
            Messages.addGlobalError(e.getMessageKey(), e.getParams());
            FacesContext.getCurrentInstance().validationFailed();
        }
    }

    /** Confirmed delete of {@link #getSelected()}. */
    public void delete() {
        if (selected != null) {
            employees.delete(selected.getId());
            Messages.addGlobalInfo("employee.deleted", selected.getFullName());
            selected = null;
        }
    }

    /** Remembers the row whose delete button was clicked, before the confirmation dialog opens. */
    public void confirmDelete(Employee employee) {
        selected = employee;
    }

    /** Suggestions for the manager {@code p:autoComplete}: anyone but the employee being edited. */
    public List<Employee> completeManager(String query) {
        return employees.complete(query, 10, selected == null ? null : selected.getId());
    }

    /** @return today, the latest hire date the date picker allows */
    public LocalDate getToday() {
        return LocalDate.now();
    }

    public EmployeeLazyDataModel getModel() {
        return model;
    }

    public List<Department> getDepartments() {
        return departments;
    }

    public EmployeeStatus[] getStatuses() {
        return EmployeeStatus.values();
    }

    public Employee getSelected() {
        return selected;
    }

    public void setSelected(Employee selected) {
        this.selected = selected;
    }
}
