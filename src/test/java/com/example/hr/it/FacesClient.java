package com.example.hr.it;

import org.htmlunit.BrowserVersion;
import org.htmlunit.FormEncodingType;
import org.htmlunit.HttpMethod;
import org.htmlunit.Page;
import org.htmlunit.WebClient;
import org.htmlunit.WebRequest;
import org.htmlunit.WebResponse;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlCheckBoxInput;
import org.htmlunit.html.HtmlFileInput;
import org.htmlunit.html.HtmlForm;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlOption;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlRadioButtonInput;
import org.htmlunit.html.HtmlSelect;
import org.htmlunit.html.HtmlSubmitInput;
import org.htmlunit.html.HtmlTextArea;
import org.htmlunit.util.KeyDataPair;
import org.htmlunit.util.NameValuePair;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A small HTTP-level Faces client for the integration tests.
 *
 * <p>HtmlUnit loads pages and submits forms like a browser with JavaScript switched off (its JavaScript engine
 * cannot run the ES2015+ code of PrimeFaces 16). What the PrimeFaces and Faces scripts would send for an AJAX
 * request is sent by {@link #ajax}: the form's fields plus the {@code jakarta.faces.partial.*} parameters, with the
 * {@code Faces-Request: partial/ajax} header. The server runs the real lifecycle and answers with a
 * {@code <partial-response>}, which the tests inspect.
 */
final class FacesClient implements AutoCloseable {

    private static final Pattern VIEW_STATE = Pattern.compile(
            "<update id=\"[^\"]*jakarta\\.faces\\.ViewState[^\"]*\"><!\\[CDATA\\[(.*?)]]>");
    private static final Pattern REDIRECT = Pattern.compile("<redirect url=\"([^\"]+)\"");

    final WebClient web;
    private final String base;
    private String viewState;

    FacesClient(String base) {
        this.base = base;
        web = new WebClient(BrowserVersion.FIREFOX);
        web.getOptions().setJavaScriptEnabled(false);
        web.getOptions().setCssEnabled(false);
        web.getOptions().setThrowExceptionOnFailingStatusCode(false);
        web.getOptions().setPrintContentOnFailingStatusCode(false);
    }

    /** GET a page (a path or an absolute URL); remembers its view state for the following AJAX requests. */
    HtmlPage get(String path) throws IOException {
        return remember(web.getPage(path.startsWith("http") ? path : base + path));
    }

    /** Remembers the view state of a page reached by clicking or submitting. */
    HtmlPage remember(Page page) {
        if (page instanceof HtmlPage html) {
            DomElement state = html.querySelector("input[name='jakarta.faces.ViewState']");
            viewState = state == null ? null : state.getAttribute("value");
            return html;
        }
        throw new AssertionError("Expected an HTML page but got " + page.getWebResponse().getContentType()
                + " (" + page.getWebResponse().getStatusCode() + ")");
    }

    /**
     * Sends a Faces AJAX request, as {@code <f:ajax>} or a PrimeFaces component would.
     *
     * @param page    the page that holds the form
     * @param formId  the form to submit
     * @param source  client id of the component that fires the request (also sent as a parameter, which is how
     *                command components know they were "clicked")
     * @param execute client ids to process
     * @param render  client ids to update
     * @param params  extra or replacement parameters, such as input values or PrimeFaces table parameters
     * @return the partial response
     */
    Partial ajax(HtmlPage page, String formId, String source, String execute, String render,
                 Map<String, String> params) throws IOException {
        HtmlForm form = (HtmlForm) page.getElementById(formId);
        Map<String, String> values = fields(form);
        values.put("jakarta.faces.ViewState", viewState);
        values.put("jakarta.faces.partial.ajax", "true");
        values.put("jakarta.faces.source", source);
        values.put("jakarta.faces.partial.execute", execute);
        values.put("jakarta.faces.partial.render", render);
        values.put(source, source);
        values.putAll(params);
        WebRequest request = new WebRequest(action(page, form), HttpMethod.POST);
        request.setAdditionalHeader("Faces-Request", "partial/ajax");
        request.setAdditionalHeader("X-Requested-With", "XMLHttpRequest");
        request.setRequestParameters(pairs(values));
        return send(request);
    }

    /** Uploads a file the way the advanced {@code p:fileUpload} does: a multipart AJAX request. */
    Partial upload(HtmlPage page, String formId, String uploadId, String render, File file) throws IOException {
        HtmlForm form = (HtmlForm) page.getElementById(formId);
        Map<String, String> values = fields(form);
        values.put("jakarta.faces.ViewState", viewState);
        values.put("jakarta.faces.partial.ajax", "true");
        values.put("jakarta.faces.source", uploadId);
        values.put("jakarta.faces.partial.execute", uploadId);
        values.put("jakarta.faces.partial.render", render);
        values.put(uploadId + "_totalFilesCount", "1");
        List<NameValuePair> pairs = pairs(values);
        pairs.add(new KeyDataPair(uploadId, file, file.getName(), "text/csv", StandardCharsets.UTF_8));
        WebRequest request = new WebRequest(action(page, form), HttpMethod.POST);
        request.setEncodingType(FormEncodingType.MULTIPART);
        request.setAdditionalHeader("Faces-Request", "partial/ajax");
        request.setRequestParameters(pairs);
        return send(request);
    }

    private static URL action(HtmlPage page, HtmlForm form) throws IOException {
        try {
            return page.getUrl().toURI().resolve(form.getActionAttribute()).toURL();
        } catch (java.net.URISyntaxException e) {
            throw new IOException(e);
        }
    }

    private Partial send(WebRequest request) throws IOException {
        WebResponse response = web.loadWebResponse(request);
        String xml = response.getContentAsString(StandardCharsets.UTF_8);
        Matcher state = VIEW_STATE.matcher(xml);
        if (state.find()) {
            viewState = state.group(1);
        }
        return new Partial(response.getStatusCode(), xml);
    }

    /** The successful controls of a form, as a browser would submit them (without any button). */
    private static Map<String, String> fields(HtmlForm form) {
        Map<String, String> values = new LinkedHashMap<>();
        for (DomNode node : form.querySelectorAll("input")) {
            HtmlInput input = (HtmlInput) node;
            String name = input.getNameAttribute();
            if (name.isEmpty() || input instanceof HtmlSubmitInput || input instanceof HtmlFileInput
                    || "button".equals(input.getTypeAttribute())) {
                continue;
            }
            if ((input instanceof HtmlCheckBoxInput || input instanceof HtmlRadioButtonInput) && !input.isChecked()) {
                continue;
            }
            values.put(name, input.getValue());
        }
        for (DomNode node : form.querySelectorAll("select")) {
            HtmlSelect select = (HtmlSelect) node;
            List<HtmlOption> selected = select.getSelectedOptions();
            if (!selected.isEmpty()) {
                values.put(select.getNameAttribute(), selected.getFirst().getValueAttribute());
            }
        }
        for (DomNode node : form.querySelectorAll("textarea")) {
            HtmlTextArea area = (HtmlTextArea) node;
            values.put(area.getAttribute("name"), area.getText());
        }
        return values;
    }

    private static List<NameValuePair> pairs(Map<String, String> values) {
        List<NameValuePair> pairs = new ArrayList<>();
        values.forEach((k, v) -> pairs.add(new NameValuePair(k, v == null ? "" : v)));
        return pairs;
    }

    /** @return {@code url} made absolute against the application's base URL */
    String absolute(String url) {
        return URI.create(base + "/").resolve(url).toString();
    }

    @Override
    public void close() {
        web.close();
    }

    /** A {@code <partial-response>}. */
    record Partial(int status, String xml) {

        /** @return the redirect URL of the response, or {@code null} */
        String redirect() {
            Matcher m = REDIRECT.matcher(xml);
            return m.find() ? m.group(1).replace("&amp;", "&") : null;
        }

        /** @return whether PrimeFaces is told that validation failed (the dialog then stays open) */
        boolean validationFailed() {
            return xml.contains("validationFailed&#34;:true") || xml.contains("\"validationFailed\":true");
        }

        /** @return the number of table rows in the response */
        int rows() {
            return (int) Pattern.compile("<tr data-ri=").matcher(xml).results().count();
        }

        boolean contains(String text) {
            return xml.contains(text);
        }
    }
}
