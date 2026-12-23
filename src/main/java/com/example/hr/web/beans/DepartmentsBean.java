package com.example.hr.web.beans;

import com.example.hr.model.Department;
import com.example.hr.model.Employee;
import com.example.hr.service.BusinessException;
import com.example.hr.service.DepartmentService;
import com.example.hr.service.DepartmentStat;
import com.example.hr.service.EmployeeFilter;
import com.example.hr.service.EmployeeService;
import com.example.hr.service.SortOrder;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.omnifaces.util.Messages;

import java.util.List;
import java.util.Locale;

/**
 * {@code @RequestScoped}: the departments page uses plain Faces components ({@code h:}) with {@code f:ajax}.
 * Nothing needs to survive between requests: the form posts all the values it needs every time.
 */
@Named
@RequestScoped
public class DepartmentsBean {

    @Inject
    private DepartmentService departments;

    @Inject
    private EmployeeService employees;

    private final Department newDepartment = new Department();
    private Long browseId;
    private List<DepartmentStat> stats;

    public List<DepartmentStat> getStats() {
        if (stats == null) {
            stats = departments.statistics();
        }
        return stats;
    }

    /** "Add" button. The form's inputs are validated by Bean Validation on {@link Department}. */
    public String create() {
        try {
            newDepartment.setCode(newDepartment.getCode().toUpperCase(Locale.ROOT));
            departments.create(newDepartment);
            FacesContext.getCurrentInstance().getExternalContext().getFlash().setKeepMessages(true);
            Messages.addGlobalInfo("department.created", newDepartment.getName());
            // post/redirect/get with an implicit navigation outcome
            return "departments?faces-redirect=true";
        } catch (BusinessException e) {
            Messages.addError("departmentForm:code", e.getMessageKey(), e.getParams());
            return null;
        }
    }

    /** Row "Delete" button; refused for departments that still have employees. */
    public void delete(Long id) {
        try {
            departments.delete(id);
            Messages.addGlobalInfo("department.deleted");
            stats = null;
        } catch (BusinessException e) {
            Messages.addGlobalError(e.getMessageKey(), e.getParams());
        }
    }

    /** @return employees of the department chosen in the "browse" menu (updated with {@code f:ajax}) */
    public List<Employee> getBrowseEmployees() {
        if (browseId == null) {
            return List.of();
        }
        return employees.search(new EmployeeFilter(null, null, null, browseId, null),
                List.of(new SortOrder("lastName", true)), 0, 100);
    }

    public Department getNewDepartment() {
        return newDepartment;
    }

    public Long getBrowseId() {
        return browseId;
    }

    public void setBrowseId(Long browseId) {
        this.browseId = browseId;
    }
}
