package com.campusgigs.presentation.common;

import com.campusgigs.dto.GigDto;
import com.campusgigs.model.AccountStatus;
import com.campusgigs.model.ApplicationStatus;
import com.campusgigs.model.DisputeDecision;
import com.campusgigs.model.DisputeStatus;
import com.campusgigs.model.GigStatus;
import com.campusgigs.model.Role;

import java.time.LocalDate;

/** Turns roles and statuses into the words shown on screen and marks late work. */
public final class StatusFormat {

    private StatusFormat() {
    }

    /** A readable name for a gig status; ASSIGNED reads "In progress". */
    public static String gigStatus(GigStatus status) {
        return switch (status) {
            case OPEN -> "Open";
            case ASSIGNED -> "In progress";
            case SUBMITTED -> "Submitted";
            case APPROVED -> "Approved";
            case DISPUTED -> "Disputed";
            case RESOLVED -> "Resolved";
            case CANCELLED -> "Cancelled";
        };
    }

    /** A readable name for an application status. */
    public static String applicationStatus(ApplicationStatus status) {
        return switch (status) {
            case PENDING -> "Pending";
            case ACCEPTED -> "Accepted";
            case REJECTED -> "Not chosen";
            case WITHDRAWN -> "Withdrawn";
        };
    }

    /** A readable name for a role, for example "Freelancer". */
    public static String role(Role role) {
        return switch (role) {
            case ADMIN -> "Admin";
            case CLIENT -> "Client";
            case FREELANCER -> "Freelancer";
        };
    }

    /** A readable name for an account status. */
    public static String accountStatus(AccountStatus status) {
        return switch (status) {
            case ACTIVE -> "Active";
            case SUSPENDED -> "Suspended";
            case DEACTIVATED -> "Deactivated";
        };
    }

    /** A readable name for a dispute status. */
    public static String disputeStatus(DisputeStatus status) {
        return switch (status) {
            case OPEN -> "Open";
            case RESOLVED -> "Resolved";
        };
    }

    /** What the administrator decided, in words. */
    public static String disputeDecision(DisputeDecision decision) {
        return switch (decision) {
            case RELEASE -> "Paid to freelancer";
            case REFUND -> "Refunded to client";
        };
    }

    /** True when the freelancer is still working on the gig and its deadline has passed. */
    public static boolean isOverdue(GigDto gig, LocalDate today) {
        return gig.status() == GigStatus.ASSIGNED && gig.deadline().isBefore(today);
    }
}
