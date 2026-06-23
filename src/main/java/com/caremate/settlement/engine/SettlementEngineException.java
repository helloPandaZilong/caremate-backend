package com.caremate.settlement.engine;

public class SettlementEngineException extends RuntimeException {

    public SettlementEngineException(String message) {
        super(message);
    }

    public SettlementEngineException(String message, Throwable cause) {
        super(message, cause);
    }
}
