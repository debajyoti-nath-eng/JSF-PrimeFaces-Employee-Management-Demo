package com.example.hr.web.beans;

import com.example.hr.model.Employee;
import com.example.hr.model.EmployeeStatus;
import com.example.hr.service.EmployeeFilter;
import com.example.hr.service.EmployeeService;
import com.example.hr.service.SortOrder;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Lazy model of the employee {@code p:dataTable}: the table asks for one page at a time, and the sorting,
 * filtering and paging are done by the database (see {@link EmployeeService#search}). Only one page of rows is
 * ever held in the view state.
 */
public class EmployeeLazyDataModel extends LazyDataModel<Employee> {

    private final EmployeeService service;

    public EmployeeLazyDataModel(EmployeeService service) {
        this.service = service;
    }

    @Override
    public int count(Map<String, FilterMeta> filterBy) {
        return service.count(toFilter(filterBy));
    }

    @Override
    public List<Employee> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        List<SortOrder> sort = sortBy.values().stream()
                .filter(SortMeta::isActive)
                .sorted(Comparator.comparingInt(SortMeta::getPriority))
                .map(s -> new SortOrder(s.getField(), s.getOrder() == org.primefaces.model.SortOrder.ASCENDING))
                .toList();
        return service.search(toFilter(filterBy), sort, first, pageSize);
    }

    /** Maps the table's filters (keyed by column field) to the service's filter record. */
    static EmployeeFilter toFilter(Map<String, FilterMeta> filterBy) {
        return new EmployeeFilter(
                text(filterBy, FilterMeta.GLOBAL_FILTER_KEY),
                text(filterBy, "lastName"),
                text(filterBy, "jobTitle"),
                id(text(filterBy, "department.id")),
                status(text(filterBy, "status")));
    }

    private static String text(Map<String, FilterMeta> filterBy, String key) {
        FilterMeta meta = filterBy == null ? null : filterBy.get(key);
        Object value = meta == null ? null : meta.getFilterValue();
        return value == null || value.toString().isBlank() ? null : value.toString();
    }

    private static Long id(String value) {
        try {
            return value == null ? null : Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static EmployeeStatus status(String value) {
        try {
            return value == null ? null : EmployeeStatus.valueOf(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Row keys let the table keep the selection across pages. */
    @Override
    public String getRowKey(Employee employee) {
        return employee.getId() == null ? null : employee.getId().toString();
    }

    @Override
    public Employee getRowData(String rowKey) {
        try {
            return service.findById(Long.valueOf(rowKey)).orElse(null);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
