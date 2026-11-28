package com.campusgigs.dao.hibernate;

import com.campusgigs.dao.ReportDao;
import com.campusgigs.model.ApplicationStatus;
import com.campusgigs.model.GigStatus;
import com.campusgigs.model.Role;
import com.campusgigs.model.TokenTotal;
import com.campusgigs.model.TransactionType;
import org.hibernate.SessionFactory;
import org.hibernate.query.SelectionQuery;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Hibernate implementation of {@link ReportDao}: grouped counts and sums in HQL. */
public class ReportDaoHibernate extends BaseHibernateDao implements ReportDao {

    public ReportDaoHibernate(SessionFactory sessionFactory) {
        super(sessionFactory);
    }

    @Override
    public Map<Role, Long> countNewUsersByRole(LocalDate from, LocalDate to) {
        return countBy("select e.role, count(*) from UserEntity e", "e.createdAt", "e.role", from, to,
                new EnumMap<>(Role.class), Role.class);
    }

    @Override
    public Map<GigStatus, Long> countNewGigsByStatus(LocalDate from, LocalDate to) {
        return countBy("select e.status, count(*) from GigEntity e", "e.createdAt", "e.status", from, to,
                new EnumMap<>(GigStatus.class), GigStatus.class);
    }

    @Override
    public Map<ApplicationStatus, Long> countNewApplicationsByStatus(LocalDate from, LocalDate to) {
        return countBy("select e.status, count(*) from ApplicationEntity e", "e.submittedAt", "e.status", from, to,
                new EnumMap<>(ApplicationStatus.class), ApplicationStatus.class);
    }

    @Override
    public List<TokenTotal> sumTransactionsByType(LocalDate from, LocalDate to) {
        String hql = "select e.type, count(*), coalesce(sum(e.amount), 0) from TransactionEntity e"
                + dayFilter("e.createdAt", from, to) + " group by e.type order by e.type";
        return withSession(session -> {
            SelectionQuery<Object[]> query = session.createSelectionQuery(hql, Object[].class);
            setDays(query, from, to);
            return query.getResultList().stream()
                    .map(row -> new TokenTotal((TransactionType) row[0], ((Number) row[1]).longValue(),
                            ((Number) row[2]).longValue()))
                    .toList();
        });
    }

    /** Runs a "select key, count(*)" query limited to the days and grouped by the key. */
    private <K extends Enum<K>> Map<K, Long> countBy(String select, String dateField, String key, LocalDate from,
                                                     LocalDate to, Map<K, Long> result, Class<K> keyType) {
        String hql = select + dayFilter(dateField, from, to) + " group by " + key;
        return withSession(session -> {
            SelectionQuery<Object[]> query = session.createSelectionQuery(hql, Object[].class);
            setDays(query, from, to);
            for (Object[] row : query.getResultList()) {
                result.put(keyType.cast(row[0]), ((Number) row[1]).longValue());
            }
            return result;
        });
    }

    /** The where clause for the days; {@code to} is included by comparing with the start of the next day. */
    private static String dayFilter(String dateField, LocalDate from, LocalDate to) {
        StringBuilder where = new StringBuilder(" where 1 = 1");
        if (from != null) {
            where.append(" and ").append(dateField).append(" >= :from");
        }
        if (to != null) {
            where.append(" and ").append(dateField).append(" < :to");
        }
        return where.toString();
    }

    private static void setDays(SelectionQuery<?> query, LocalDate from, LocalDate to) {
        if (from != null) {
            query.setParameter("from", from.atStartOfDay());
        }
        if (to != null) {
            query.setParameter("to", to.plusDays(1).atStartOfDay());
        }
    }
}
