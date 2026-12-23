package com.example.hr.web.beans;

import com.example.hr.service.EmployeeFilter;
import org.primefaces.model.FilterMeta;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Opens package-private helpers of the beans to tests in other packages. */
public final class EmployeeLazyDataModelAccess {

    private EmployeeLazyDataModelAccess() {
    }

    public static EmployeeFilter toFilter(Map<String, FilterMeta> filters) {
        return EmployeeLazyDataModel.toFilter(filters);
    }

    public static Locale bestMatch(List<Locale> preferred) {
        return LocaleBean.bestMatch(preferred.iterator());
    }
}
