package com.campusgigs.dao;

import java.util.function.Supplier;

/**
 * Runs business work as one atomic unit. Every DAO call made inside the work
 * joins the same transaction; any exception rolls everything back.
 * Services use this interface so they never touch Hibernate types.
 */
public interface TransactionManager {

    /** Runs the work in a transaction and returns its result. */
    <T> T call(Supplier<T> work);

    /** Runs the work in a transaction. */
    void run(Runnable work);

    /**
     * Runs the action once the transaction running on this thread has committed, or at once when
     * no transaction is running. If the transaction rolls back, the action never runs.
     * <p>
     * Services publish their events through this, so a service called inside another service's
     * transaction never announces a change that is later rolled back.
     *
     * @param action the work to do after the commit, for example publishing an event
     */
    default void afterCommit(Runnable action) {
        action.run();
    }
}
