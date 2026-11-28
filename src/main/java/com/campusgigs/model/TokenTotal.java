package com.campusgigs.model;

/**
 * How many ledger entries of one type were made in a period, and how many tokens they moved.
 * Used by the token movements report.
 */
public record TokenTotal(TransactionType type, long entries, long amount) {
}
