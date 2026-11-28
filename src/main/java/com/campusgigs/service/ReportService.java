package com.campusgigs.service;

import com.campusgigs.dto.ReportDto;
import com.campusgigs.dto.ReportType;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Administrator reports on platform activity, token movements and disputes, with CSV export (F13).
 * Only an active ADMIN may use it; the check is made in every method.
 */
public interface ReportService {

    /**
     * Builds a report. {@code from} and {@code to} limit it to those days, both included; a null day
     * means "no limit". The disputes report ignores the days.
     *
     * @throws com.campusgigs.exception.ValidationException if the caller is not an admin or {@code from}
     *                                                      is after {@code to}
     */
    ReportDto generate(long adminId, ReportType type, LocalDate from, LocalDate to);

    /**
     * Writes the report to a CSV file (UTF-8, header row first), replacing the file if it exists.
     *
     * @throws com.campusgigs.exception.ValidationException if the caller is not an admin
     * @throws IOException                                  if the file cannot be written
     */
    void exportCsv(long adminId, ReportDto report, Path file) throws IOException;
}
