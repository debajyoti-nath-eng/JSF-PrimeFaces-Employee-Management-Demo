package com.example.hr.service;

import java.util.List;

/**
 * Outcome of a CSV import.
 *
 * @param fileName the uploaded file name
 * @param imported number of employees saved
 * @param errors   one entry per rejected line
 */
public record ImportResult(String fileName, int imported, List<RowError> errors) {

    /**
     * A rejected line.
     *
     * @param line    the line number in the file (the header is line 1)
     * @param message why it was rejected
     */
    public record RowError(int line, String message) {
    }
}
