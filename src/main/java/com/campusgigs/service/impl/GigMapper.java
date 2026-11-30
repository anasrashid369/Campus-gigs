package com.campusgigs.service.impl;

import com.campusgigs.dto.GigDto;
import com.campusgigs.model.Gig;
import com.campusgigs.model.GigStatus;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Turns a {@link Gig} into a {@link GigDto}. */
final class GigMapper {

    private GigMapper() {
    }

    static GigDto toDto(Gig gig) {
        return toDto(gig, gig.status(), gig.assignedFreelancerId());
    }

    /** The gig as it is after a change that has just been saved. */
    static GigDto toDto(Gig gig, GigStatus status, Long assignedFreelancerId) {
        return new GigDto(gig.gigId(), gig.clientId(), gig.categoryId(), assignedFreelancerId,
                gig.title(), gig.description(), gig.budget(), gig.deadline(), status, gig.createdAt());
    }

    /**
     * The gig with the names of its client and hired freelancer.
     *
     * @param namesById full names by user id; a missing id leaves that name null
     */
    static GigDto toDto(Gig gig, Map<Long, String> namesById) {
        Long freelancerId = gig.assignedFreelancerId();
        return new GigDto(gig.gigId(), gig.clientId(), gig.categoryId(), freelancerId,
                gig.title(), gig.description(), gig.budget(), gig.deadline(), gig.status(), gig.createdAt(),
                namesById.get(gig.clientId()), freelancerId == null ? null : namesById.get(freelancerId));
    }

    /** The user ids of the clients and hired freelancers of these gigs, each once. */
    static Set<Long> peopleOf(List<Gig> gigs) {
        Set<Long> ids = new LinkedHashSet<>();
        for (Gig gig : gigs) {
            ids.add(gig.clientId());
            if (gig.assignedFreelancerId() != null) {
                ids.add(gig.assignedFreelancerId());
            }
        }
        return ids;
    }
}
