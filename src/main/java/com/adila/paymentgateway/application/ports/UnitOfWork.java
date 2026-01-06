package com.adila.paymentgateway.application.ports;

/**
 * Port interface for transaction management.
 * Ensures atomic operations across repositories.
 */
public interface UnitOfWork {

    /**
     * Begin a new unit of work (transaction).
     */
    void begin();

    /**
     * Commit the current unit of work.
     */
    void commit();

    /**
     * Rollback the current unit of work.
     */
    void rollback();

    /**
     * Execute work within a transaction.
     */
    <T> T executeInTransaction(TransactionCallback<T> callback);

    /**
     * Execute work within a transaction (no return value).
     */
    void executeInTransaction(VoidTransactionCallback callback);

    @FunctionalInterface
    interface TransactionCallback<T> {
        T execute();
    }

    @FunctionalInterface
    interface VoidTransactionCallback {
        void execute();
    }
}
