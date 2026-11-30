package com.campusgigs.dto;

import com.campusgigs.model.GigStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A gig as the screens see it. {@code assignedFreelancerId} is null until a
 * freelancer is hired. The budget is in whole tokens.
 * <p>
 * {@code clientName} and {@code freelancerName} are filled by the lists that show people
 * (the client's My Gigs, admin monitoring); they are null everywhere else, and
 * {@code freelancerName} is null while no freelancer is hired.
 */
public record GigDto(long gigId, long clientId, long categoryId, Long assignedFreelancerId,
                     String title, String description, long budget, LocalDate deadline,
                     GigStatus status, LocalDateTime createdAt,
                     String clientName, String freelancerName) {

    /** A gig without the people's names. */
    public GigDto(long gigId, long clientId, long categoryId, Long assignedFreelancerId,
                  String title, String description, long budget, LocalDate deadline,
                  GigStatus status, LocalDateTime createdAt) {
        this(gigId, clientId, categoryId, assignedFreelancerId, title, description, budget, deadline,
                status, createdAt, null, null);
    }
}
