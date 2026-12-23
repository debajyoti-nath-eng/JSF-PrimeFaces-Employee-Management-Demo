package com.example.hr.web.beans;

import com.example.hr.service.CsvImportService;
import com.example.hr.service.ImportResult;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.omnifaces.util.Messages;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.file.UploadedFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;

/**
 * {@code @ViewScoped}: the CSV import page ({@code admin/import.xhtml}, a protected view). {@code p:fileUpload}
 * calls {@link #upload} once per file; the results of the files uploaded so far are kept for the page.
 */
@Named
@ViewScoped
public class ImportBean implements Serializable {

    @Inject
    private CsvImportService importer;

    private ImportResult result;

    /** {@code p:fileUpload listener}: imports the file and reports the outcome in the growl. */
    public void upload(FileUploadEvent event) throws IOException {
        UploadedFile file = event.getFile();
        try (InputStream in = file.getInputStream()) {
            result = importer.importCsv(file.getFileName(), in);
        }
        if (result.errors().isEmpty()) {
            Messages.addGlobalInfo("import.done", result.imported(), result.fileName());
        } else {
            Messages.addGlobalWarn("import.partial", result.imported(), result.fileName(), result.errors().size());
        }
    }

    public ImportResult getResult() {
        return result;
    }

    /** @return the header line the file must start with */
    public String getHeader() {
        return CsvImportService.HEADER;
    }
}
