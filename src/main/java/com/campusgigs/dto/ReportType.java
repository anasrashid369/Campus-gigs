package com.campusgigs.dto;

/** The administrator reports (F13). */
public enum ReportType {

    /** New users, gigs and applications in a period. */
    PLATFORM_ACTIVITY("Platform activity", true),
    /** Ledger entries and tokens moved per transaction type in a period. */
    TOKEN_MOVEMENTS("Token movements", true),
    /** Every dispute with its parties, status and decision. */
    DISPUTES("Disputes", false);

    private final String label;
    private final boolean usesDates;

    ReportType(String label, boolean usesDates) {
        this.label = label;
        this.usesDates = usesDates;
    }

    /** The name shown to the user. */
    public String label() {
        return label;
    }

    /** Whether the report can be limited to a range of days. */
    public boolean usesDates() {
        return usesDates;
    }
}
