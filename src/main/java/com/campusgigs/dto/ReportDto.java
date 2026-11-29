package com.campusgigs.dto;

import java.util.List;
import java.util.Objects;

/**
 * A finished report: a title, the column headings and the rows as text, ready to show in a table
 * or to export as CSV. Numbers are written without thousands separators so spreadsheets read them.
 */
public record ReportDto(ReportType type, String title, List<String> headers, List<List<String>> rows) {

    public ReportDto {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(title, "title");
        headers = List.copyOf(headers);
        rows = rows.stream().map(List::copyOf).toList();
    }
}
