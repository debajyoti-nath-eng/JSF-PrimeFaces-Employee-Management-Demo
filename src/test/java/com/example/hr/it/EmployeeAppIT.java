package com.example.hr.it;

import org.htmlunit.Page;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlSelect;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end tests against the running application (Failsafe runs them in {@code mvn verify}, after
 * {@code jetty:start} launched the app on {@code it.baseUrl}). Pages, forms, flows, redirects, the flash scope,
 * CSRF tokens and the AJAX requests of PrimeFaces and {@code f:ajax} all go through the real Faces lifecycle; see
 * {@link FacesClient} for how AJAX is sent without a JavaScript engine.
 */
class EmployeeAppIT {

    private static final String BASE = System.getProperty("it.baseUrl", "http://localhost:8081");
    private static final String TABLE = "listForm:employees";

    private FacesClient client;

    @BeforeEach
    void open() {
        client = new FacesClient(BASE);
    }

    @AfterEach
    void close() {
        client.close();
    }

    private static String text(HtmlPage page) {
        return page.asNormalizedText();
    }

    /** The page source: growl messages are rendered into a script, so they are not part of the page text. */
    private static String html(HtmlPage page) {
        return page.getWebResponse().getContentAsString(StandardCharsets.UTF_8).replace("\\-", "-");
    }

    private static void type(HtmlPage page, String id, String value) {
        ((HtmlInput) page.getElementById(id)).setValue(value);
    }

    private static HtmlElement element(HtmlPage page, String id) {
        HtmlElement element = page.getHtmlElementById(id);
        assertNotNull(element, id);
        return element;
    }

    @Test
    void dashboardShowsFiguresAndCharts() throws IOException {
        HtmlPage page = client.get("/");
        assertEquals(200, page.getWebResponse().getStatusCode());
        assertEquals("Dashboard · HR Demo", page.getTitleText());
        assertTrue(page.getElementById("headcount:value").asNormalizedText().matches("\\d+"));
        assertTrue(Integer.parseInt(page.getElementById("departments:value").asNormalizedText()) >= 6);
        String html = page.getWebResponse().getContentAsString();
        assertNotNull(page.getElementById("headcountChart_canvas"), "p:chart renders a canvas");
        assertTrue(html.contains("\"type\":\"bar\"") && html.contains("\"type\":\"doughnut\"")
                && html.contains("\"type\":\"line\""));
    }

    @Test
    void quickSearchSuggestsAndOpensTheEmployee() throws IOException {
        HtmlPage page = client.get("/");
        FacesClient.Partial suggestions = client.ajax(page, "searchForm", "searchForm:quickSearch",
                "searchForm:quickSearch", "searchForm:quickSearch",
                Map.of("searchForm:quickSearch_query", "olivia", "searchForm:quickSearch_input", "olivia"));
        assertTrue(suggestions.contains("Olivia Smith"), suggestions.xml());

        FacesClient.Partial selected = client.ajax(page, "searchForm", "searchForm:quickSearch",
                "searchForm:quickSearch", "@none", Map.of(
                        "jakarta.faces.behavior.event", "itemSelect", "jakarta.faces.partial.event", "itemSelect",
                        "searchForm:quickSearch_input", "Olivia Smith", "searchForm:quickSearch_hinput", "1",
                        "searchForm:quickSearch_itemSelect", "1"));
        assertNotNull(selected.redirect(), selected.xml());
        assertTrue(selected.redirect().contains("employee.xhtml?id=1"), selected.xml());
    }

    @Test
    void lazyTablePagesAndFiltersInTheDatabase() throws IOException {
        HtmlPage page = client.get("/employees.xhtml");
        assertEquals(10, page.querySelectorAll("#listForm\\:employees_data > tr").size());
        String report = page.querySelector("#listForm\\:employees .ui-paginator-current").asNormalizedText();
        assertTrue(report.matches("1-10 of \\d+"), report);

        FacesClient.Partial page3 = client.ajax(page, "listForm", TABLE, TABLE, TABLE, Map.of(
                TABLE + "_pagination", "true", TABLE + "_first", "20", TABLE + "_rows", "10",
                TABLE + "_skipChildren", "true", TABLE + "_encodeFeature", "true"));
        assertEquals(10, page3.rows(), page3.xml());
        assertFalse(page3.contains(">E-1001<"), page3.xml());

        FacesClient.Partial filtered = client.ajax(page, "listForm", TABLE, TABLE, TABLE, Map.of(
                TABLE + "_filtering", "true", TABLE + "_encodeFeature", "true",
                TABLE + ":globalFilter", "olivia.smith"));
        assertEquals(1, filtered.rows(), filtered.xml());
        assertTrue(filtered.contains("Olivia Smith"));

        FacesClient.Partial terminated = client.ajax(page, "listForm", TABLE, TABLE, TABLE, Map.of(
                TABLE + "_filtering", "true", TABLE + "_encodeFeature", "true",
                TABLE + ":globalFilter", "", TABLE + ":statusFilter_input", "TERMINATED"));
        assertTrue(terminated.rows() > 0, terminated.xml());
        assertTrue(terminated.contains("Terminated") && !terminated.contains(">Active<"), terminated.xml());
    }

    @Test
    void dialogValidatesThenCreatesAnEmployee() throws IOException {
        HtmlPage page = client.get("/employees.xhtml");
        FacesClient.Partial opened = client.ajax(page, "listForm", "listForm:newButton", "listForm:newButton",
                "dialogForm:employeeDialog", Map.of());
        assertTrue(opened.contains("New employee"), opened.xml());
        String code = opened.xml().replaceAll("(?s).*id=\"dialogForm:codeField:code\"[^>]*value=\"(E-\\d{4})\".*", "$1");
        assertTrue(code.matches("E-\\d{4}"), code);

        // the dialog's inputs were rendered by the AJAX update, not in the page we hold: send them all
        Map<String, String> form = new HashMap<>(Map.of(
                "dialogForm:firstNameField:firstName", "",
                "dialogForm:lastNameField:lastName", "",
                "dialogForm:emailField:email", "",
                "dialogForm:jobTitleField:jobTitle", "",
                "dialogForm:salaryField:salary_input", "",
                "dialogForm:salaryField:salary_hinput", ""));
        form.putAll(Map.of(
                "dialogForm:codeField:code", code,
                "dialogForm:statusField:status_input", "ACTIVE",
                "dialogForm:phoneField:phone", "call me",
                "dialogForm:hireDateField:hireDate_input", "2024-05-06",
                "dialogForm:departmentField:department_input", "",
                "dialogForm:managerField:manager_input", "", "dialogForm:managerField:manager_hinput", ""));
        String execute = "dialogForm:dialogContent dialogForm:saveButton";
        String render = "dialogForm:dialogContent " + TABLE;
        FacesClient.Partial invalid = client.ajax(page, "dialogForm", "dialogForm:saveButton", execute, render, form);
        assertTrue(invalid.validationFailed(), invalid.xml());
        assertTrue(invalid.contains("Last name: must not be blank"), invalid.xml());
        assertTrue(invalid.contains("Phone: must be a phone number"));
        assertTrue(invalid.contains("Department: must not be null"));

        String email = "it." + System.nanoTime() + "@example.com";
        form.putAll(Map.of(
                "dialogForm:firstNameField:firstName", "Integration",
                "dialogForm:lastNameField:lastName", "Tester",
                "dialogForm:emailField:email", email,
                "dialogForm:phoneField:phone", "+44.20.7946/0999",
                "dialogForm:jobTitleField:jobTitle", "QA Engineer",
                "dialogForm:departmentField:department_input", "1",
                "dialogForm:salaryField:salary_input", "61000",
                "dialogForm:salaryField:salary_hinput", "61000"));
        FacesClient.Partial saved = client.ajax(page, "dialogForm", "dialogForm:saveButton", execute, render, form);
        assertFalse(saved.validationFailed(), saved.xml());
        assertTrue(saved.contains("Employee Integration Tester was created."), saved.xml());

        // the details page shows the phone number as normalised by the custom converter
        FacesClient.Partial found = client.ajax(page, "listForm", TABLE, TABLE, TABLE, Map.of(
                TABLE + "_filtering", "true", TABLE + "_encodeFeature", "true", TABLE + ":globalFilter", email));
        assertEquals(1, found.rows(), found.xml());
        String id = found.xml().replaceAll("(?s).*employee\\.xhtml\\?id=(\\d+).*", "$1");
        HtmlPage details = client.get("/employee.xhtml?id=" + id);
        assertTrue(text(details).contains("+44 20 7946 0999"), text(details));
    }

    @Test
    void customValidatorRejectsADuplicateEmailOnBlur() throws IOException {
        HtmlPage page = client.get("/employees.xhtml");
        client.ajax(page, "listForm", "listForm:newButton", "listForm:newButton", "dialogForm:employeeDialog", Map.of());
        FacesClient.Partial blur = client.ajax(page, "dialogForm", "dialogForm:emailField:email",
                "dialogForm:emailField:email", "dialogForm:emailField", Map.of(
                        "jakarta.faces.behavior.event", "blur", "jakarta.faces.partial.event", "blur",
                        "dialogForm:emailField:email", "OLIVIA.SMITH@example.com"));
        assertTrue(blur.contains("is already used by another employee"), blur.xml());
    }

    @Test
    void editsAndDeletesAnEmployee() throws IOException {
        HtmlPage page = client.get("/employees.xhtml");
        String row = TABLE + ":3";
        FacesClient.Partial edit = client.ajax(page, "listForm", row + ":editButton", row + ":editButton",
                "dialogForm:employeeDialog", Map.of());
        assertTrue(edit.contains("Edit employee"), edit.xml());
        assertTrue(edit.contains("value=\"E-1004\""), "row 4 is E-1004");

        HtmlPage fresh = client.get("/employees.xhtml");
        FacesClient.Partial confirm = client.ajax(fresh, "listForm", TABLE + ":9:deleteButton",
                TABLE + ":9:deleteButton", "deleteForm", Map.of());
        assertTrue(confirm.contains("This cannot be undone"), confirm.xml());
        String name = confirm.xml().replaceAll("(?s).*Delete ([^?<]+)\\? This cannot be undone.*", "$1");
        FacesClient.Partial deleted = client.ajax(fresh, "deleteForm", "deleteForm:confirmDelete",
                "deleteForm:confirmDelete", TABLE, Map.of());
        assertTrue(deleted.contains("Employee " + name + " was deleted."), deleted.xml());
    }

    @Test
    void exportsCsvExcelAndPdf() throws IOException {
        String[][] exports = {
            {"exportCsv", "text/csv"},
            {"exportXlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"},
            {"exportPdf", "application/pdf"}};
        for (String[] export : exports) {
            HtmlPage page = client.get("/employees.xhtml");
            Page file = element(page, "listForm:" + export[0]).click();
            assertEquals(export[1], file.getWebResponse().getContentType(), export[0]);
            assertTrue(file.getWebResponse().getResponseHeaderValue("Content-Disposition").contains("employees."));
            if (export[0].equals("exportCsv")) {
                String csv = file.getWebResponse().getContentAsString(StandardCharsets.UTF_8);
                assertTrue(csv.startsWith("\"Code\",\"Name\",\"E-mail\""), csv);
                assertTrue(csv.contains("\"Olivia Smith\"") && csv.contains("\"Active\""), csv);
                assertFalse(csv.contains("Edit"), "the action column is not exported");
            }
        }
    }

    @Test
    void detailsPageAndNotFound() throws IOException {
        HtmlPage page = client.get("/employee.xhtml?id=2");
        assertEquals(200, page.getWebResponse().getStatusCode());
        assertEquals("E-1002", page.querySelector("[id$='code']").asNormalizedText());
        assertTrue(text(page).contains("Colleagues in the department"));

        HtmlPage missing = client.get("/employee.xhtml?id=99999");
        assertEquals(404, missing.getWebResponse().getStatusCode());
        assertTrue(text(missing).contains("does not exist"));
        assertEquals(404, client.get("/employee.xhtml").getWebResponse().getStatusCode());
        assertEquals(404, client.get("/no-such-page.xhtml").getWebResponse().getStatusCode());
    }

    @Test
    void protectedViewNeedsTheTokenFromALink() throws IOException {
        HtmlPage direct = client.get("/admin/import.xhtml");
        assertEquals(403, direct.getWebResponse().getStatusCode());
        assertTrue(text(direct).contains("protected view"));

        HtmlPage dashboard = client.get("/");
        HtmlElement link = (HtmlElement) dashboard.querySelector("a[href*='/admin/import.xhtml']");
        assertTrue(link.getAttribute("href").contains("jakarta.faces.Token="));
        HtmlPage importPage = client.remember(link.click());
        assertEquals(200, importPage.getWebResponse().getStatusCode());
        assertEquals("Import employees · HR Demo", importPage.getTitleText());

        // a token from another session is refused too
        try (FacesClient other = new FacesClient(BASE)) {
            HtmlPage stolen = other.get(link.getAttribute("href"));
            assertEquals(403, stolen.getWebResponse().getStatusCode());
        }
    }

    @Test
    void importsACsvFileWithFileUpload() throws IOException {
        HtmlPage dashboard = client.get("/");
        HtmlPage page = client.remember(
                ((HtmlElement) dashboard.querySelector("a[href*='/admin/import.xhtml']")).click());
        File csv = File.createTempFile("employees", ".csv");
        csv.deleteOnExit();
        long n = System.nanoTime() % 900;
        Files.writeString(csv.toPath(), """
                code,firstName,lastName,email,jobTitle,department,hireDate,salary,status
                E-7%03d,Alan,Turing,alan.turing.%d@example.com,Engineer,ENG,2023-06-23,98000,ACTIVE
                E-7%03d,Bad,Line,not-an-email,Engineer,ENG,2023-06-23,98000,ACTIVE
                """.formatted(n, System.nanoTime(), n + 1));
        FacesClient.Partial result = client.upload(page, "importForm", "importForm:upload", "importForm:result", csv);
        assertTrue(result.contains("1 employees imported from " + csv.getName()), result.xml());
        assertTrue(result.contains("email: must be a well-formed email address"), result.xml());
    }

    @Test
    void departmentsPageUsesStandardAjaxAndPostRedirectGet() throws IOException {
        HtmlPage page = client.get("/departments.xhtml");
        FacesClient.Partial browse = client.ajax(page, "browseForm", "browseForm:browse", "browseForm:browse",
                "browseForm:browseList", Map.of("jakarta.faces.behavior.event", "valueChange",
                        "jakarta.faces.partial.event", "change", "browseForm:browse", "2"));
        assertTrue(browse.contains("ui-chip"), browse.xml());

        FacesClient.Partial blur = client.ajax(page, "departmentForm", "departmentForm:code", "departmentForm:code",
                "departmentForm:codeMessage", Map.of("jakarta.faces.behavior.event", "blur",
                        "jakarta.faces.partial.event", "blur", "departmentForm:code", "q1"));
        assertTrue(blur.contains("Code: must be 2 to 5 capital letters"), blur.xml());

        type(page, "departmentForm:code", "q1");
        type(page, "departmentForm:name", "x");
        HtmlPage invalid = client.remember(element(page, "departmentForm:add").click());
        assertTrue(text(invalid).contains("Name: at least 3 characters"), text(invalid));

        long t = System.nanoTime();
        String code = "Q" + (char) ('A' + t % 26) + (char) ('A' + (t / 26) % 26) + (char) ('A' + (t / 676) % 26);
        type(invalid, "departmentForm:code", code);
        type(invalid, "departmentForm:name", "Quality " + code);
        HtmlPage created = client.remember(element(invalid, "departmentForm:add").click());
        assertTrue(created.getUrl().getPath().endsWith("/departments.xhtml"), "redirected after the POST");
        assertTrue(html(created).contains("Department Quality " + code + " was created."), "flash message after the redirect");
        assertTrue(created.getElementById("tableForm:departments").asNormalizedText().contains(code));

        HtmlElement deleteEng = null;
        for (DomNode tr : created.querySelectorAll("#tableForm\\:departments tbody tr")) {
            if (tr.asNormalizedText().startsWith("ENG")) {
                deleteEng = (HtmlElement) tr.querySelector("input[type=submit]");
            }
        }
        assertNotNull(deleteEng);
        HtmlPage refused = client.remember(deleteEng.click());
        assertTrue(html(refused).contains("cannot be deleted"), html(refused));
    }

    @Test
    void onboardingFlowCreatesAnEmployee() throws IOException {
        HtmlPage employees = client.get("/employees.xhtml");
        String entry = employees.getWebResponse().getContentAsString()
                .replaceAll("(?s).*window\\.open\\('(\\\\/onboarding[^']+)'.*", "$1")
                .replace("\\/", "/").replace("\\x26", "&").replace("\\-", "-");
        assertTrue(entry.contains("jffi=onboarding"), entry);
        HtmlPage step1 = client.get(entry);
        assertTrue(text(step1).contains("Person"), text(step1));

        String email = "flow." + System.nanoTime() + "@example.com";
        type(step1, "personForm:emailField:email", email);
        type(step1, "personForm:firstNameField:firstName", "Flow");
        type(step1, "personForm:lastNameField:lastName", "Hire");
        HtmlPage step2 = client.remember(element(step1, "personForm:next").click());
        assertNotNull(step2.getElementById("jobForm:jobTitleField:jobTitle"), text(step2));

        HtmlPage stillStep2 = client.remember(element(step2, "jobForm:next").click());
        assertTrue(text(stillStep2).contains("Job title: must not be blank"), "validation keeps the user on step 2");

        ((HtmlSelect) stillStep2.getElementById("jobForm:departmentField:department_input"))
                .setSelectedAttribute("3", true);
        type(stillStep2, "jobForm:jobTitleField:jobTitle", "Analyst");
        type(stillStep2, "jobForm:salaryField:salary_input", "52000");
        type(stillStep2, "jobForm:salaryField:salary_hinput", "52000");
        HtmlPage review = client.remember(element(stillStep2, "jobForm:next").click());
        assertTrue(text(review).contains(email), text(review));

        HtmlPage back = client.remember(element(review, "reviewForm:back").click());
        assertEquals("Analyst", ((HtmlInput) back.getElementById("jobForm:jobTitleField:jobTitle")).getValue(),
                "the @FlowScoped bean keeps the draft between pages");
        HtmlPage review2 = client.remember(element(back, "jobForm:next").click());
        HtmlPage list = client.remember(element(review2, "reviewForm:finish").click());
        assertEquals("Employees · HR Demo", list.getTitleText());
        assertTrue(html(list).contains("Employee Flow Hire was created."), "flash message after the flow");

        // the flow has ended: its pages cannot be used any more
        HtmlPage outside = client.get("/onboarding/review.xhtml");
        assertEquals("Dashboard · HR Demo", outside.getTitleText());
        assertTrue(html(outside).contains("Start the new-hire wizard"), html(outside));
    }

    @Test
    void languageMenuSwitchesLanguageForTheSession() throws IOException {
        HtmlPage page = client.get("/employees.xhtml");
        FacesClient.Partial changed = client.ajax(page, "menuForm", "menuForm:language", "menuForm:language",
                "@none", Map.of("jakarta.faces.behavior.event", "valueChange", "jakarta.faces.partial.event", "change",
                        "menuForm:language", "fr"));
        assertNotNull(changed.redirect(), changed.xml());
        HtmlPage fr = client.get(client.absolute(changed.redirect()));
        assertEquals("Employés · Démo RH", fr.getTitleText());
        assertTrue(text(fr).contains("Tous les employés"));
        assertEquals("Tableau de bord · Démo RH", client.get("/").getTitleText(), "kept in the session");
        // messages created before rendering (here by a view action) use the session's language too
        String notice = html(client.get("/onboarding/review.xhtml"));
        assertTrue(notice.contains("embauche doit"), notice);

        try (FacesClient german = new FacesClient(BASE)) {
            german.web.addRequestHeader("Accept-Language", "de-DE,de;q=0.9");
            assertEquals("Übersicht · HR-Demo", german.get("/").getTitleText(), "the browser's language by default");
        }
    }

    @Test
    void expiredViewStateReloadsThePage() throws IOException {
        HtmlPage page = client.get("/employees.xhtml");
        FacesClient.Partial stale = client.ajax(page, "listForm", "listForm:newButton", "listForm:newButton",
                "dialogForm:employeeDialog", Map.of("jakarta.faces.ViewState", "-1:-1"));
        assertNotNull(stale.redirect(), stale.xml());
        String reloaded = html(client.get(client.absolute(stale.redirect())));
        assertTrue(reloaded.contains("The page had expired"), reloaded);
    }

    @Test
    void securityBasics() throws IOException, InterruptedException {
        HttpClient http = HttpClient.newHttpClient();
        for (String path : new String[]{"/WEB-INF/web.xml", "/WEB-INF/templates/layout.xhtml", "/resources/hr/field.xhtml"}) {
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(BASE + path)).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertNotEquals(200, r.statusCode(), path);
        }
        HttpResponse<String> dashboard = http.send(HttpRequest.newBuilder(URI.create(BASE + "/dashboard.xhtml")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertTrue(dashboard.headers().firstValue("Set-Cookie").orElse("").contains("HttpOnly"));
        assertTrue(dashboard.body().contains("jakarta.faces.ViewState"));
    }
}
