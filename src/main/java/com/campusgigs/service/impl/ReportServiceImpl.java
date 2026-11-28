package com.campusgigs.service.impl;

import com.campusgigs.dao.DisputeDao;
import com.campusgigs.dao.GigDao;
import com.campusgigs.dao.ReportDao;
import com.campusgigs.dao.UserDao;
import com.campusgigs.dto.ReportDto;
import com.campusgigs.dto.ReportType;
import com.campusgigs.exception.ResourceNotFoundException;
import com.campusgigs.exception.ValidationException;
import com.campusgigs.model.AccountStatus;
import com.campusgigs.model.ApplicationStatus;
import com.campusgigs.model.Dispute;
import com.campusgigs.model.DisputeStatus;
import com.campusgigs.model.Gig;
import com.campusgigs.model.GigStatus;
import com.campusgigs.model.Role;
import com.campusgigs.model.TokenTotal;
import com.campusgigs.model.TransactionType;
import com.campusgigs.model.User;
import com.campusgigs.service.ReportService;
import com.campusgigs.util.CsvExporter;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Default {@link ReportService}. */
public class ReportServiceImpl implements ReportService {

    static final List<String> ACTIVITY_HEADERS = List.of("Area", "Item", "Count");
    static final List<String> TOKEN_HEADERS = List.of("Type", "Entries", "Tokens");
    static final List<String> DISPUTE_HEADERS = List.of("Dispute", "Gig", "Client", "Freelancer", "Raised by",
            "Budget", "Status", "Decision", "Resolved at");

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ReportDao reportDao;
    private final DisputeDao disputeDao;
    private final GigDao gigDao;
    private final UserDao userDao;

    public ReportServiceImpl(ReportDao reportDao, DisputeDao disputeDao, GigDao gigDao, UserDao userDao) {
        this.reportDao = Objects.requireNonNull(reportDao, "reportDao");
        this.disputeDao = Objects.requireNonNull(disputeDao, "disputeDao");
        this.gigDao = Objects.requireNonNull(gigDao, "gigDao");
        this.userDao = Objects.requireNonNull(userDao, "userDao");
    }

    @Override
    public ReportDto generate(long adminId, ReportType type, LocalDate from, LocalDate to) {
        requireAdmin(adminId);
        if (type == null) {
            throw new ValidationException("Choose a report.");
        }
        if (type.usesDates() && from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("The first day cannot be after the last day.");
        }
        return switch (type) {
            case PLATFORM_ACTIVITY -> platformActivity(from, to);
            case TOKEN_MOVEMENTS -> tokenMovements(from, to);
            case DISPUTES -> disputes();
        };
    }

    @Override
    public void exportCsv(long adminId, ReportDto report, Path file) throws IOException {
        requireAdmin(adminId);
        Objects.requireNonNull(report, "report");
        Objects.requireNonNull(file, "file");
        CsvExporter.write(file, report.headers(), report.rows());
    }

    private ReportDto platformActivity(LocalDate from, LocalDate to) {
        List<List<String>> rows = new ArrayList<>();
        Map<Role, Long> users = reportDao.countNewUsersByRole(from, to);
        rows.add(row("Users", "New clients", users.getOrDefault(Role.CLIENT, 0L)));
        rows.add(row("Users", "New freelancers", users.getOrDefault(Role.FREELANCER, 0L)));
        rows.add(row("Users", "New administrators", users.getOrDefault(Role.ADMIN, 0L)));

        Map<GigStatus, Long> gigs = reportDao.countNewGigsByStatus(from, to);
        rows.add(row("Gigs", "Posted", total(gigs)));
        for (GigStatus status : GigStatus.values()) {
            rows.add(row("Gigs", "Now " + label(status).toLowerCase(Locale.ROOT), gigs.getOrDefault(status, 0L)));
        }

        Map<ApplicationStatus, Long> applications = reportDao.countNewApplicationsByStatus(from, to);
        rows.add(row("Applications", "Submitted", total(applications)));
        for (ApplicationStatus status : ApplicationStatus.values()) {
            rows.add(row("Applications", "Now " + label(status).toLowerCase(Locale.ROOT), applications.getOrDefault(status, 0L)));
        }
        return new ReportDto(ReportType.PLATFORM_ACTIVITY, title(ReportType.PLATFORM_ACTIVITY, from, to),
                ACTIVITY_HEADERS, rows);
    }

    /** One row per transaction type, in a fixed order, so types without entries show as 0. */
    private ReportDto tokenMovements(LocalDate from, LocalDate to) {
        Map<TransactionType, TokenTotal> totals = new HashMap<>();
        for (TokenTotal total : reportDao.sumTransactionsByType(from, to)) {
            totals.put(total.type(), total);
        }
        List<List<String>> rows = new ArrayList<>();
        for (TransactionType type : TransactionType.values()) {
            TokenTotal total = totals.getOrDefault(type, new TokenTotal(type, 0, 0));
            rows.add(List.of(typeLabel(type), String.valueOf(total.entries()), String.valueOf(total.amount())));
        }
        return new ReportDto(ReportType.TOKEN_MOVEMENTS, title(ReportType.TOKEN_MOVEMENTS, from, to),
                TOKEN_HEADERS, rows);
    }

    /** Every dispute, newest first. */
    private ReportDto disputes() {
        List<Dispute> disputes = new ArrayList<>(disputeDao.findByStatus(DisputeStatus.OPEN));
        disputes.addAll(disputeDao.findByStatus(DisputeStatus.RESOLVED));
        disputes.sort(Comparator.comparingLong(Dispute::disputeId).reversed());

        Map<Long, String> names = new HashMap<>();
        List<List<String>> rows = new ArrayList<>();
        for (Dispute dispute : disputes) {
            Gig gig = gigDao.findById(dispute.gigId())
                    .orElseThrow(() -> new ResourceNotFoundException("Gig not found"));
            rows.add(List.of(
                    String.valueOf(dispute.disputeId()),
                    gig.title(),
                    name(names, gig.clientId()),
                    gig.assignedFreelancerId() == null ? "" : name(names, gig.assignedFreelancerId()),
                    name(names, dispute.raisedBy()),
                    String.valueOf(gig.budget()),
                    label(dispute.status()),
                    dispute.decision() == null ? "" : label(dispute.decision()),
                    dispute.resolvedAt() == null ? "" : DATE_TIME.format(dispute.resolvedAt())));
        }
        return new ReportDto(ReportType.DISPUTES, "Disputes (all)", DISPUTE_HEADERS, rows);
    }

    /** The title with the days the report covers, for example "Token movements, 2026-11-01 to 2026-11-28". */
    static String title(ReportType type, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return type.label() + ", all time";
        }
        if (from == null) {
            return type.label() + ", up to " + to;
        }
        if (to == null) {
            return type.label() + ", from " + from;
        }
        return type.label() + ", " + from + " to " + to;
    }

    /** "ESCROW_HOLD" becomes "Escrow hold". */
    static String label(Enum<?> value) {
        String words = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private static String typeLabel(TransactionType type) {
        return type == TransactionType.TOPUP ? "Top-up" : label(type);
    }

    private static List<String> row(String area, String item, long count) {
        return List.of(area, item, String.valueOf(count));
    }

    private static long total(Map<?, Long> counts) {
        return counts.values().stream().mapToLong(Long::longValue).sum();
    }

    private String name(Map<Long, String> names, long userId) {
        return names.computeIfAbsent(userId, id -> userDao.findById(id).map(User::fullName).orElse("User " + id));
    }

    private void requireAdmin(long userId) {
        User user = userDao.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.role() != Role.ADMIN || user.accountStatus() != AccountStatus.ACTIVE) {
            throw new ValidationException("Only an administrator can run reports.");
        }
    }
}
