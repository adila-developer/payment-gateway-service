package com.adila.paymentgateway.infrastructure.persistence;

import com.adila.paymentgateway.application.ports.UnitOfWork;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation of UnitOfWork using Spring's transaction management.
 */
@Component
@RequiredArgsConstructor
public class UnitOfWorkImpl implements UnitOfWork {

    @Override
    public void begin() {
        // Spring manages transaction start automatically
    }

    @Override
    public void commit() {
        // Spring manages commit automatically
    }

    @Override
    public void rollback() {
        // Spring handles rollback via exception propagation
    }

    @Override
    @Transactional
    public <T> T executeInTransaction(TransactionCallback<T> callback) {
        return callback.execute();
    }

    @Override
    @Transactional
    public void executeInTransaction(VoidTransactionCallback callback) {
        callback.execute();
    }
}
