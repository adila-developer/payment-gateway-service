package com.adila.paymentgateway.application.exception;

/**
 * Exception for transaction-related errors.
 */
public class TransactionException extends PaymentGatewayException {

    private final String transactionId;

    public TransactionException(ErrorCode errorCode, String transactionId, String details) {
        super(errorCode, details);
        this.transactionId = transactionId;
    }

    public TransactionException(ErrorCode errorCode, String transactionId, Throwable cause) {
        super(errorCode, cause);
        this.transactionId = transactionId;
    }

    public String getTransactionId() {
        return transactionId;
    }

    /**
     * Transaction failed.
     */
    public static TransactionException failed(String transactionId, String reason) {
        return new TransactionException(ErrorCode.TRANSACTION_FAILED, transactionId, reason);
    }

    /**
     * Transaction declined by provider.
     */
    public static TransactionException declined(String transactionId, String reason) {
        return new TransactionException(ErrorCode.TRANSACTION_DECLINED, transactionId, reason);
    }

    /**
     * Reference transaction failed.
     */
    public static TransactionException referenceTransactionFailed(String transactionId, Throwable cause) {
        return new TransactionException(ErrorCode.REFERENCE_TRANSACTION_FAILED, transactionId, cause);
    }

    /**
     * Reference transaction failed with details.
     */
    public static TransactionException referenceTransactionFailed(String transactionId, String details) {
        return new TransactionException(ErrorCode.REFERENCE_TRANSACTION_FAILED, transactionId, details);
    }
}
