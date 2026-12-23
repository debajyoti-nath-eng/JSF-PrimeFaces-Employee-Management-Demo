package com.example.hr.model;

/**
 * Employment status. The pages show it with the {@code hr:statusTag} composite component and import the
 * constants with OmniFaces {@code <o:importConstants>}.
 */
public enum EmployeeStatus {
    ACTIVE("success"),
    ON_LEAVE("warning"),
    TERMINATED("danger");

    private final String severity;

    EmployeeStatus(String severity) {
        this.severity = severity;
    }

    /** @return the PrimeFaces {@code p:tag} severity used to show this status */
    public String getSeverity() {
        return severity;
    }

    /** @return the resource bundle key of the display name, for example {@code status.ON_LEAVE} */
    public String getMessageKey() {
        return "status." + name();
    }
}
