package com.campusgigs.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.campusgigs.dao.DisputeDao;
import com.campusgigs.dao.GigDao;
import com.campusgigs.dao.ReportDao;
import com.campusgigs.dao.UserDao;
import com.campusgigs.dto.ReportDto;
import com.campusgigs.dto.ReportType;
import com.campusgigs.exception.ValidationException;
import com.campusgigs.model.AccountStatus;
import com.campusgigs.model.ApplicationStatus;
import com.campusgigs.model.Dispute;
import com.campusgigs.model.DisputeDecision;
import com.campusgigs.model.DisputeStatus;
import com.campusgigs.model.Gig;
import com.campusgigs.model.GigStatus;
import com.campusgigs.model.Role;
import com.campusgigs.model.TokenTotal;
import com.campusgigs.model.TransactionType;
import com.campusgigs.model.User;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    private static final long ADMIN = 9;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 24, 12, 0);
    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 28);

    @Mock ReportDao reportDao;
    @Mock DisputeDao disputeDao;
    @Mock GigDao gigDao;
    @Mock UserDao userDao;
    @InjectMocks ReportServiceImpl service;

    private static User user(long id, Role role, String name, AccountStatus status) {
        return new User(id, role, name, "u" + id + "@example.com", "hash", status, NOW);
    }

    @BeforeEach
    void setUp() {
        lenient().when(userDao.findById(ADMIN))
                .thenReturn(Optional.of(user(ADMIN, Role.ADMIN, "Admin", AccountStatus.ACTIVE)));
        lenient().when(userDao.findById(1))
                .thenReturn(Optional.of(user(1, Role.CLIENT, "Ali Raza", AccountStatus.ACTIVE)));
        lenient().when(userDao.findById(2))
                .thenReturn(Optional.of(user(2, Role.FREELANCER, "Sara Khan", AccountStatus.ACTIVE)));
        lenient().when(userDao.findById(8))
                .thenReturn(Optional.of(user(8, Role.ADMIN, "Old admin", AccountStatus.SUSPENDED)));
    }

    // ---- who may use it ----

    @Test
    void onlyAnActiveAdminCanRunAReport() {
        assertThrows(ValidationException.class, () -> service.generate(1, ReportType.DISPUTES, null, null));
        assertThrows(ValidationException.class, () -> service.generate(8, ReportType.DISPUTES, null, null));
        verifyNoInteractions(reportDao, disputeDao);
    }

    @Test
    void onlyAnActiveAdminCanExport(@TempDir Path folder) {
        ReportDto report = new ReportDto(ReportType.DISPUTES, "Disputes", List.of("A"), List.of());
        Path file = folder.resolve("report.csv");

        assertThrows(ValidationException.class, () -> service.exportCsv(1, report, file));
        assertFalse(Files.exists(file));
    }

    @Test
    void theFirstDayCannotBeAfterTheLastDay() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> service.generate(ADMIN, ReportType.TOKEN_MOVEMENTS, TO, FROM));

        assertEquals("The first day cannot be after the last day.", error.getMessage());
    }

    @Test
    void aReportMustBeChosen() {
        assertThrows(ValidationException.class, () -> service.generate(ADMIN, null, null, null));
    }

    // ---- platform activity ----

    @Test
    void platformActivityCountsNewUsersGigsAndApplicationsInThePeriod() {
        when(reportDao.countNewUsersByRole(FROM, TO)).thenReturn(Map.of(Role.CLIENT, 4L, Role.FREELANCER, 7L));
        when(reportDao.countNewGigsByStatus(FROM, TO))
                .thenReturn(Map.of(GigStatus.OPEN, 3L, GigStatus.APPROVED, 2L));
        when(reportDao.countNewApplicationsByStatus(FROM, TO))
                .thenReturn(Map.of(ApplicationStatus.PENDING, 5L, ApplicationStatus.ACCEPTED, 2L));

        ReportDto report = service.generate(ADMIN, ReportType.PLATFORM_ACTIVITY, FROM, TO);

        assertEquals("Platform activity, 2026-11-01 to 2026-11-28", report.title());
        assertEquals(List.of("Area", "Item", "Count"), report.headers());
        List<List<String>> rows = report.rows();
        assertEquals(List.of("Users", "New clients", "4"), rows.get(0));
        assertEquals(List.of("Users", "New freelancers", "7"), rows.get(1));
        assertEquals(List.of("Users", "New administrators", "0"), rows.get(2));
        assertEquals(List.of("Gigs", "Posted", "5"), rows.get(3));
        assertEquals(List.of("Gigs", "Now open", "3"), rows.get(4));
        assertEquals(List.of("Gigs", "Now assigned", "0"), rows.get(5));
        assertEquals(List.of("Gigs", "Now approved", "2"), rows.get(7));
        int applications = 4 + GigStatus.values().length;
        assertEquals(List.of("Applications", "Submitted", "7"), rows.get(applications));
        assertEquals(List.of("Applications", "Now pending", "5"), rows.get(applications + 1));
        assertEquals(applications + 1 + ApplicationStatus.values().length, rows.size());
    }

    // ---- token movements ----

    @Test
    void tokenMovementsListEveryTypeAndShowZeroForTypesWithoutEntries() {
        when(reportDao.sumTransactionsByType(null, TO)).thenReturn(List.of(
                new TokenTotal(TransactionType.TOPUP, 3, 7500),
                new TokenTotal(TransactionType.PLATFORM_FEE, 1, 75)));

        ReportDto report = service.generate(ADMIN, ReportType.TOKEN_MOVEMENTS, null, TO);

        assertEquals("Token movements, up to 2026-11-28", report.title());
        assertEquals(List.of(
                List.of("Top-up", "3", "7500"),
                List.of("Escrow hold", "0", "0"),
                List.of("Escrow release", "0", "0"),
                List.of("Escrow refund", "0", "0"),
                List.of("Platform fee", "1", "75"),
                List.of("Withdrawal", "0", "0")), report.rows());
    }

    // ---- disputes ----

    @Test
    void theDisputesReportListsEveryDisputeNewestFirstWithItsPartiesAndOutcome() {
        Gig gig = new Gig(10, 1, 3, 2L, "Logo design", "Description", 1500, LocalDate.of(2026, 12, 31),
                GigStatus.DISPUTED, NOW);
        when(gigDao.findById(10)).thenReturn(Optional.of(gig));
        when(disputeDao.findByStatus(DisputeStatus.OPEN)).thenReturn(List.of(
                new Dispute(7, 10, 2, null, "Not paid", DisputeStatus.OPEN, null, null)));
        when(disputeDao.findByStatus(DisputeStatus.RESOLVED)).thenReturn(List.of(
                new Dispute(4, 10, 1, ADMIN, "Late", DisputeStatus.RESOLVED, DisputeDecision.REFUND,
                        LocalDateTime.of(2026, 11, 20, 9, 5))));

        ReportDto report = service.generate(ADMIN, ReportType.DISPUTES, FROM, TO);

        assertEquals("Disputes (all)", report.title());
        assertEquals(List.of(
                List.of("7", "Logo design", "Ali Raza", "Sara Khan", "Sara Khan", "1500", "Open", "", ""),
                List.of("4", "Logo design", "Ali Raza", "Sara Khan", "Ali Raza", "1500", "Resolved", "Refund",
                        "2026-11-20 09:05")), report.rows());
    }

    @Test
    void theDisputesReportIgnoresTheDays() {
        when(disputeDao.findByStatus(DisputeStatus.OPEN)).thenReturn(List.of());
        when(disputeDao.findByStatus(DisputeStatus.RESOLVED)).thenReturn(List.of());

        assertEquals(List.of(), service.generate(ADMIN, ReportType.DISPUTES, TO, FROM).rows());
    }

    // ---- titles and export ----

    @Test
    void theTitleSaysWhichDaysTheReportCovers() {
        assertEquals("Token movements, all time", ReportServiceImpl.title(ReportType.TOKEN_MOVEMENTS, null, null));
        assertEquals("Token movements, from 2026-11-01",
                ReportServiceImpl.title(ReportType.TOKEN_MOVEMENTS, FROM, null));
    }

    @Test
    void exportsTheReportAsCsv(@TempDir Path folder) throws Exception {
        ReportDto report = new ReportDto(ReportType.TOKEN_MOVEMENTS, "Token movements",
                List.of("Type", "Entries", "Tokens"), List.of(List.of("Top-up", "3", "7500")));
        Path file = folder.resolve("tokens.csv");

        service.exportCsv(ADMIN, report, file);

        assertEquals("﻿Type,Entries,Tokens\r\nTop-up,3,7500\r\n", Files.readString(file, StandardCharsets.UTF_8));
    }
}
