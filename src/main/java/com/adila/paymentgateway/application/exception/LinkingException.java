package com.adila.paymentgateway.application.exception;

/**
 * Base exception for account linking errors.
 */
public class LinkingException extends PaymentGatewayException {

    private final String sessionId;

    public LinkingException(ErrorCode errorCode, String sessionId) {
        super(errorCode, sessionId);
        this.sessionId = sessionId;
    }

    public LinkingException(ErrorCode errorCode, String sessionId, String details) {
        super(errorCode, details);
        this.sessionId = sessionId;
    }

    public LinkingException(ErrorCode errorCode, String sessionId, Throwable cause) {
        super(errorCode, cause);
        this.sessionId = sessionId;
    }

    public String getSessionId() {
        return sessionId;
    }

    /**
     * Linking session not found.
     */
    public static class SessionNotFound extends LinkingException {
        public SessionNotFound(String sessionId) {
            super(ErrorCode.LINKING_SESSION_NOT_FOUND, sessionId);
        }
    }

    /**
     * Linking session has expired.
     */
    public static class SessionExpired extends LinkingException {
        public SessionExpired(String sessionId) {
            super(ErrorCode.LINKING_SESSION_EXPIRED, sessionId);
        }
    }

    /**
     * Linking session is in invalid state.
     */
    public static class InvalidState extends LinkingException {
        private final String currentState;

        public InvalidState(String sessionId, String currentState) {
            super(ErrorCode.LINKING_SESSION_INVALID_STATE, sessionId,
                  "current state: " + currentState);
            this.currentState = currentState;
        }

        public String getCurrentState() {
            return currentState;
        }
    }

    /**
     * Linking token is invalid or mismatched.
     */
    public static class InvalidToken extends LinkingException {
        public InvalidToken(String sessionId) {
            super(ErrorCode.LINKING_TOKEN_INVALID, sessionId, "token mismatch");
        }
    }

    /**
     * Failed to execute billing agreement with provider.
     */
    public static class ExecutionFailed extends LinkingException {
        public ExecutionFailed(String sessionId, Throwable cause) {
            super(ErrorCode.LINKING_EXECUTION_FAILED, sessionId, cause);
        }

        public ExecutionFailed(String sessionId, String details) {
            super(ErrorCode.LINKING_EXECUTION_FAILED, sessionId, details);
        }
    }
}
