package com.example.hr.web.beans;

import com.example.hr.model.Employee;
import com.example.hr.model.EmployeeStatus;
import com.example.hr.service.DepartmentService;
import com.example.hr.service.DepartmentStat;
import com.example.hr.service.EmployeeService;
import com.example.hr.web.faces.Bundles;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.omnifaces.util.Faces;
import org.omnifaces.util.Messages;
import org.primefaces.event.SelectEvent;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.List;
import java.util.Map;

/**
 * {@code @RequestScoped}: the dashboard is read-only, so its figures are simply loaded again for each request.
 * Its quick-search {@code p:autoComplete} navigates to the chosen employee's details page.
 */
@Named
@RequestScoped
public class DashboardBean {

    @Inject
    private EmployeeService employees;

    @Inject
    private DepartmentService departments;

    private List<DepartmentStat> departmentStats;
    private Map<EmployeeStatus, Long> statusCounts;
    private Map<Integer, Long> hires;
    private BigDecimal averageSalary;
    private Employee quickSearch;
    private String notice;

    /** Notices that may be requested with {@code ?notice=}; anything else is ignored. */
    private static final Map<String, String> NOTICES = Map.of("flowNotActive", "error.flowNotActive");

    @PostConstruct
    void load() {
        departmentStats = departments.statistics();
        statusCounts = employees.countByStatus();
        hires = employees.hiresPerYear();
        averageSalary = employees.averageSalary();
    }

    public String getNotice() {
        return notice;
    }

    public void setNotice(String notice) {
        this.notice = notice;
    }

    /**
     * View action: shows a whitelisted notice. Used instead of the flash scope when the redirect comes from an
     * exception thrown while a page was being rendered, when the flash can no longer be written.
     */
    public void showNotice() {
        String key = notice == null ? null : NOTICES.get(notice);
        if (key != null) {
            Messages.addGlobalWarn(key);
        }
    }

    /** @return employees that are not terminated */
    public long getHeadcount() {
        return statusCounts.get(EmployeeStatus.ACTIVE) + statusCounts.get(EmployeeStatus.ON_LEAVE);
    }

    public long getOnLeave() {
        return statusCounts.get(EmployeeStatus.ON_LEAVE);
    }

    public int getDepartmentCount() {
        return departmentStats.size();
    }

    public BigDecimal getAverageSalary() {
        return averageSalary;
    }

    /** @return the average salary formatted for the user's locale, for example "71,234 €" or "€71,234" */
    public String getAverageSalaryText() {
        NumberFormat format = NumberFormat.getCurrencyInstance(Bundles.locale());
        format.setCurrency(Currency.getInstance("EUR"));
        format.setMaximumFractionDigits(0);
        return format.format(averageSalary);
    }

    public List<DepartmentStat> getDepartmentStats() {
        return departmentStats;
    }

    public List<Employee> getRecentHires() {
        return employees.recentHires(5);
    }

    /** @return Chart.js JSON for {@code p:chart} */
    public String getHeadcountChart() {
        return ChartFactory.headcountByDepartment(departmentStats, Bundles.text("dashboard.headcount"));
    }

    public String getStatusChart() {
        return ChartFactory.byStatus(statusCounts, s -> Bundles.text(s.getMessageKey()));
    }

    public String getHiresChart() {
        return ChartFactory.hiresPerYear(hires, Bundles.text("dashboard.hires"));
    }

    /** Suggestions of the quick search. */
    public List<Employee> complete(String query) {
        return employees.complete(query, 8, null);
    }

    /** {@code p:ajax event="itemSelect"}: open the chosen employee. */
    public void onSelect(SelectEvent<Employee> event) throws IOException {
        Faces.redirect("employee.xhtml?id=%s", event.getObject().getId().toString());
    }

    public Employee getQuickSearch() {
        return quickSearch;
    }

    public void setQuickSearch(Employee quickSearch) {
        this.quickSearch = quickSearch;
    }
}
