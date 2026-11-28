package com.campusgigs.dao;

import com.campusgigs.model.ApplicationStatus;
import com.campusgigs.model.GigStatus;
import com.campusgigs.model.Role;
import com.campusgigs.model.TokenTotal;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Totals for the administrator reports (F13). Every method counts the rows created between
 * {@code from} and {@code to}, both days included; a null day means "no limit" on that side.
 * Keys with no rows are left out of the maps.
 */
public interface ReportDao {

    /** New user accounts per role. */
    Map<Role, Long> countNewUsersByRole(LocalDate from, LocalDate to);

    /** Gigs posted in the period, per current status. */
    Map<GigStatus, Long> countNewGigsByStatus(LocalDate from, LocalDate to);

    /** Applications submitted in the period, per current status. */
    Map<ApplicationStatus, Long> countNewApplicationsByStatus(LocalDate from, LocalDate to);

    /** Number of ledger entries and tokens moved per transaction type. */
    List<TokenTotal> sumTransactionsByType(LocalDate from, LocalDate to);
}
