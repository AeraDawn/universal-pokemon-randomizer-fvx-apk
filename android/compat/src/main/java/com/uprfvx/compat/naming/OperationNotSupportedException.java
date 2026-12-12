package com.uprfvx.compat.naming;

/**
 * Stand-in for {@code javax.naming.OperationNotSupportedException} (javax.naming is not on Android).
 */
public class OperationNotSupportedException extends Exception {
    public OperationNotSupportedException() {
        super();
    }

    public OperationNotSupportedException(String explanation) {
        super(explanation);
    }
}
