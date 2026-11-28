package com.campusgigs.dao.hibernate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.campusgigs.model.ApplicationStatus;
import com.campusgigs.model.GigStatus;
import com.campusgigs.model.Role;
import com.campusgigs.model.TokenTotal;
import com.campusgigs.model.TransactionType;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Runs against the local MySQL database (skipped when it is not configured or not running).
 * Other rows may exist, so each test compares the totals before and after adding its own rows.
 */
class ReportDaoHibernateTest {

    private static final LocalDate LONG_AGO = LocalDate.of(2000, 1, 1);

    private SessionFactory db;
    private ReportDaoHibernate reports;
    private long clientId;
    private long freelancerId;
    private long categoryId;
    private long gigId;

    @BeforeEach
    void setUp() {
        db = DbTestSupport.sessionFactory();
        reports = new ReportDaoHibernate(db);
    }

    @AfterEach
    void tearDown() {
        if (db == null) {
            return;
        }
        if (gigId != 0) {
            DbTestSupport.execute(db, "DELETE FROM GigApplications WHERE gig_id = ?1", gigId);
            DbTestSupport.deleteGig(db, gigId);
        }
        if (categoryId != 0) {
            DbTestSupport.deleteCategory(db, categoryId);
        }
        if (clientId != 0) {
            DbTestSupport.deleteUser(db, clientId);
        }
        if (freelancerId != 0) {
            DbTestSupport.deleteUser(db, freelancerId);
        }
    }

    private static long count(Map<?, Long> counts, Object key) {
        return counts.getOrDefault(key, 0L);
    }

    @Test
    void countsNewUsersGigsAndApplicationsCreatedToday() {
        LocalDate today = LocalDate.now();
        var usersBefore = reports.countNewUsersByRole(today, today);
        var gigsBefore = reports.countNewGigsByStatus(today, today);
        var applicationsBefore = reports.countNewApplicationsByStatus(today, today);

        clientId = DbTestSupport.createUser(db, "CLIENT");
        freelancerId = DbTestSupport.createUser(db, "FREELANCER");
        categoryId = DbTestSupport.createCategory(db);
        gigId = DbTestSupport.createGig(db, clientId, categoryId, 100);
        DbTestSupport.execute(db, "INSERT INTO GigApplications (gig_id, freelancer_id, proposal_message, status) "
                + "VALUES (?1, ?2, 'Proposal', 'PENDING')", gigId, freelancerId);

        var users = reports.countNewUsersByRole(today, today);
        assertEquals(count(usersBefore, Role.CLIENT) + 1, count(users, Role.CLIENT));
        assertEquals(count(usersBefore, Role.FREELANCER) + 1, count(users, Role.FREELANCER));
        assertEquals(count(gigsBefore, GigStatus.OPEN) + 1,
                count(reports.countNewGigsByStatus(today, today), GigStatus.OPEN));
        assertEquals(count(applicationsBefore, ApplicationStatus.PENDING) + 1,
                count(reports.countNewApplicationsByStatus(today, today), ApplicationStatus.PENDING));
    }

    @Test
    void rowsOutsideThePeriodAreNotCounted() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        var before = reports.countNewUsersByRole(LONG_AGO, yesterday);

        clientId = DbTestSupport.createUser(db, "CLIENT");

        assertEquals(count(before, Role.CLIENT), count(reports.countNewUsersByRole(LONG_AGO, yesterday), Role.CLIENT));
        assertEquals(count(reports.countNewUsersByRole(null, null), Role.CLIENT),
                count(reports.countNewUsersByRole(LONG_AGO, null), Role.CLIENT));
    }

    @Test
    void sumsTheLedgerPerType() {
        LocalDate today = LocalDate.now();
        TokenTotal before = topUps(today);
        clientId = DbTestSupport.createUser(db, "CLIENT");
        DbTestSupport.execute(db, "INSERT INTO Wallets (user_id) VALUES (?1)", clientId);
        long walletId = DbTestSupport.queryNumber(db, "SELECT wallet_id FROM Wallets WHERE user_id = ?1", clientId);
        DbTestSupport.execute(db, "INSERT INTO Transactions (wallet_id, type, amount) VALUES (?1, 'TOPUP', 250)",
                walletId);
        DbTestSupport.execute(db, "INSERT INTO Transactions (wallet_id, type, amount) VALUES (?1, 'TOPUP', 750)",
                walletId);

        TokenTotal after = topUps(today);

        assertEquals(before.entries() + 2, after.entries());
        assertEquals(before.amount() + 1000, after.amount());
    }

    private TokenTotal topUps(LocalDate day) {
        List<TokenTotal> totals = reports.sumTransactionsByType(day, day);
        return totals.stream().filter(total -> total.type() == TransactionType.TOPUP).findFirst()
                .orElse(new TokenTotal(TransactionType.TOPUP, 0, 0));
    }
}
