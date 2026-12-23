package com.example.hr.web.beans;

import com.example.hr.model.Employee;
import com.example.hr.service.EmployeeFilter;
import com.example.hr.service.EmployeeService;
import com.example.hr.service.NotFoundException;
import com.example.hr.service.SortOrder;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.omnifaces.cdi.Param;

import java.util.List;

/**
 * {@code @RequestScoped}: the read-only details page {@code employee.xhtml?id=7}. The id is injected from the
 * request parameter with OmniFaces {@link Param @Param} (converted to {@code Long} automatically), and
 * {@code <f:viewAction action="#{employeeDetails.load}">} loads the employee before the page renders.
 */
@Named("employeeDetails")
@RequestScoped
public class EmployeeDetailsBean {

    @Inject
    @Param(name = "id")
    private Long id;

    @Inject
    private EmployeeService employees;

    private Employee employee;
    private List<Employee> colleagues = List.of();

    /** View action. An unknown or missing id raises {@link NotFoundException}, which shows the 404 page. */
    public void load() {
        if (id == null) {
            throw new NotFoundException("Employee", "(no id)");
        }
        employee = employees.get(id);
        colleagues = employees.search(
                new EmployeeFilter(null, null, null, employee.getDepartment().getId(), null),
                List.of(new SortOrder("lastName", true)), 0, 50)
                .stream().filter(e -> !e.equals(employee)).toList();
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    /** @return other employees of the same department */
    public List<Employee> getColleagues() {
        return colleagues;
    }
}
