package com.example.hr.web.beans;

import com.example.hr.model.EmployeeStatus;
import com.example.hr.service.DepartmentStat;
import software.xdev.chartjs.model.charts.BarChart;
import software.xdev.chartjs.model.charts.DoughnutChart;
import software.xdev.chartjs.model.charts.LineChart;
import software.xdev.chartjs.model.data.BarData;
import software.xdev.chartjs.model.data.DoughnutData;
import software.xdev.chartjs.model.data.LineData;
import software.xdev.chartjs.model.dataset.BarDataset;
import software.xdev.chartjs.model.dataset.DoughnutDataset;
import software.xdev.chartjs.model.dataset.LineDataset;
import software.xdev.chartjs.model.options.BarOptions;
import software.xdev.chartjs.model.options.DoughnutOptions;
import software.xdev.chartjs.model.options.LegendOptions;
import software.xdev.chartjs.model.options.LineOptions;
import software.xdev.chartjs.model.options.Plugins;
import software.xdev.chartjs.model.options.scale.Scales;
import software.xdev.chartjs.model.options.scale.cartesian.linear.LinearScaleOptions;
import software.xdev.chartjs.model.options.scale.cartesian.linear.LinearTickOptions;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Builds the Chart.js configurations that {@code <p:chart value="...">} renders. PrimeFaces 14+ takes the chart
 * as a JSON string; the XDEV chartjs-java-model library (the one the PrimeFaces showcase uses) builds it with
 * typed Java objects.
 */
public final class ChartFactory {

    /** Colours of the dashboard series (blue matches the Saga theme's primary colour). */
    static final String BLUE = "#3B82F6";
    static final String TEAL = "#14B8A6";
    static final Map<EmployeeStatus, String> STATUS_COLORS = Map.of(
            EmployeeStatus.ACTIVE, "#22C55E",
            EmployeeStatus.ON_LEAVE, "#F59E0B",
            EmployeeStatus.TERMINATED, "#EF4444");

    private ChartFactory() {
    }

    /** A y axis for counts: starts at zero, whole numbers only. */
    private static Scales countAxis() {
        return new Scales().addScale(Scales.ScaleAxis.Y, new LinearScaleOptions()
                .setBeginAtZero(true)
                .setTicks(new LinearTickOptions().setPrecision(0)));
    }

    /** Bar chart: headcount per department. */
    public static String headcountByDepartment(List<DepartmentStat> stats, String seriesLabel) {
        BarDataset dataset = new BarDataset().setLabel(seriesLabel).setBackgroundColor(BLUE);
        stats.forEach(s -> dataset.addData(s.headcount()));
        BarData data = new BarData().addDataset(dataset);
        stats.forEach(s -> data.addLabel(s.code()));
        return new BarChart(data, new BarOptions()
                .setScales(countAxis())
                .setResponsive(true)
                .setMaintainAspectRatio(false)
                .setPlugins(new Plugins().setLegend(new LegendOptions().setDisplay(false))))
                .toJson();
    }

    /** Doughnut chart: employees per status, labels translated by the caller. */
    public static String byStatus(Map<EmployeeStatus, Long> counts, Function<EmployeeStatus, String> label) {
        DoughnutDataset dataset = new DoughnutDataset();
        DoughnutData data = new DoughnutData();
        counts.forEach((status, count) -> {
            dataset.addData(count);
            dataset.addBackgroundColor(STATUS_COLORS.get(status));
            data.addLabel(label.apply(status));
        });
        data.addDataset(dataset);
        return new DoughnutChart(data, new DoughnutOptions()
                .setResponsive(true)
                .setMaintainAspectRatio(false)
                .setPlugins(new Plugins().setLegend(new LegendOptions().setPosition("bottom"))))
                .toJson();
    }

    /** Line chart: hires per year. */
    public static String hiresPerYear(Map<Integer, Long> hires, String seriesLabel) {
        LineDataset dataset = new LineDataset().setLabel(seriesLabel).setBorderColor(TEAL)
                .setBackgroundColor(TEAL).setTension(0.3).setFill(false);
        LineData data = new LineData();
        hires.forEach((year, count) -> {
            data.addLabel(year.toString());
            dataset.addData(count);
        });
        data.addDataset(dataset);
        return new LineChart(data, new LineOptions()
                .setScales(countAxis())
                .setResponsive(true)
                .setMaintainAspectRatio(false)
                .setPlugins(new Plugins().setLegend(new LegendOptions().setDisplay(false))))
                .toJson();
    }
}
