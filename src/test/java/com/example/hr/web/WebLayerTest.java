package com.example.hr.web;

import com.example.hr.model.EmployeeStatus;
import com.example.hr.service.DepartmentStat;
import com.example.hr.service.EmployeeFilter;
import com.example.hr.web.beans.ChartFactory;
import com.example.hr.web.beans.EmployeeLazyDataModelAccess;
import com.example.hr.web.beans.LocaleBean;
import com.example.hr.web.converter.PhoneNumberConverter;
import com.example.hr.web.faces.Bundles;
import org.junit.jupiter.api.Test;
import org.primefaces.model.FilterMeta;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the web layer that need no running Faces lifecycle. */
class WebLayerTest {

    @Test
    void phoneNumbersAreNormalised() {
        assertEquals("+44 20 7946 0100", PhoneNumberConverter.normalize("  +44.20.7946/0100 "));
        assertEquals("+1 555 0100", PhoneNumberConverter.normalize("+1   555   0100"));
        assertNull(PhoneNumberConverter.normalize("   "));
        assertNull(PhoneNumberConverter.normalize(null));
    }

    @Test
    void bundlesFormatMessagesPerLocale() {
        assertEquals("Employee Ada was created.", Bundles.text(Locale.ENGLISH, "employee.created", "Ada"));
        assertEquals("L'employé Ada a été créé.", Bundles.text(Locale.FRENCH, "employee.created", "Ada"));
        assertEquals("Mitarbeiter Ada wurde angelegt.", Bundles.text(Locale.GERMAN, "employee.created", "Ada"));
        assertEquals("no.such.key", Bundles.text(Locale.ENGLISH, "no.such.key"));
    }

    @Test
    void everyLanguageHasEveryKey() throws IOException {
        for (String base : List.of("/com/example/hr/i18n/messages", "/ValidationMessages")) {
            Properties en = load(base + ".properties");
            for (String suffix : List.of("_fr", "_de")) {
                Properties other = load(base + suffix + ".properties");
                assertEquals(en.stringPropertyNames(), other.stringPropertyNames(), base + suffix);
            }
        }
    }

    private static Properties load(String resource) throws IOException {
        Properties p = new Properties();
        try (var in = WebLayerTest.class.getResourceAsStream(resource);
             var reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
            p.load(reader);
        }
        return p;
    }

    @Test
    void chartsAreChartJsJson() {
        String bar = ChartFactory.headcountByDepartment(List.of(
                new DepartmentStat(1L, "ENG", "Engineering", 12, BigDecimal.TEN),
                new DepartmentStat(2L, "SAL", "Sales", 7, null)), "Headcount");
        assertTrue(bar.contains("\"type\":\"bar\""), bar);
        assertTrue(bar.contains("\"labels\":[\"ENG\",\"SAL\"]"), bar);
        assertTrue(bar.contains("[12,7]"), bar);

        Map<EmployeeStatus, Long> counts = new EnumMap<>(EmployeeStatus.class);
        counts.put(EmployeeStatus.ACTIVE, 5L);
        counts.put(EmployeeStatus.ON_LEAVE, 1L);
        counts.put(EmployeeStatus.TERMINATED, 0L);
        String doughnut = ChartFactory.byStatus(counts, s -> s.name().toLowerCase());
        assertTrue(doughnut.contains("\"type\":\"doughnut\""), doughnut);
        assertTrue(doughnut.contains("[\"active\",\"on_leave\",\"terminated\"]"), doughnut);

        String line = ChartFactory.hiresPerYear(new TreeMap<>(Map.of(2024, 3L, 2025, 4L)), "Hires");
        assertTrue(line.contains("\"type\":\"line\""), line);
        assertTrue(line.contains("[\"2024\",\"2025\"]"), line);
    }

    @Test
    void tableFiltersBecomeAServiceFilter() {
        Map<String, FilterMeta> filters = new LinkedHashMap<>();
        filters.put(FilterMeta.GLOBAL_FILTER_KEY, FilterMeta.builder().field(FilterMeta.GLOBAL_FILTER_KEY).filterValue("ada").build());
        filters.put("lastName", FilterMeta.builder().field("lastName").filterValue("love").build());
        filters.put("department.id", FilterMeta.builder().field("department.id").filterValue("3").build());
        filters.put("status", FilterMeta.builder().field("status").filterValue("ON_LEAVE").build());
        filters.put("jobTitle", FilterMeta.builder().field("jobTitle").filterValue(" ").build());
        assertEquals(new EmployeeFilter("ada", "love", null, 3L, EmployeeStatus.ON_LEAVE),
                EmployeeLazyDataModelAccess.toFilter(filters));

        filters.put("department.id", FilterMeta.builder().field("department.id").filterValue("x").build());
        filters.put("status", FilterMeta.builder().field("status").filterValue("RETIRED").build());
        EmployeeFilter lenient = EmployeeLazyDataModelAccess.toFilter(filters);
        assertNull(lenient.departmentId());
        assertNull(lenient.status());
        assertEquals(EmployeeFilter.NONE, EmployeeLazyDataModelAccess.toFilter(Map.of()));
    }

    @Test
    void localeFallsBackToEnglish() {
        LocaleBean bean = new LocaleBean();
        bean.setLanguage("de");
        assertEquals(Locale.GERMAN, bean.getLocale());
        bean.setLanguage("xx");
        assertEquals(Locale.GERMAN, bean.getLocale());
        assertEquals("Français", bean.displayName(Locale.FRENCH));
        assertEquals(Locale.FRENCH, EmployeeLazyDataModelAccess.bestMatch(List.of(Locale.JAPANESE, Locale.CANADA_FRENCH)));
        assertEquals(Locale.ENGLISH, EmployeeLazyDataModelAccess.bestMatch(List.of(Locale.JAPANESE)));
    }
}
