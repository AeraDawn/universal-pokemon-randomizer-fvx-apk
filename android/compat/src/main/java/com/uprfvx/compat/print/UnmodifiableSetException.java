package com.uprfvx.compat.print;

/**
 * Stand-in for {@code javax.print.attribute.UnmodifiableSetException} (javax.print is not on Android).
 */
public class UnmodifiableSetException extends RuntimeException {
    public UnmodifiableSetException() {
        super();
    }

    public UnmodifiableSetException(String message) {
        super(message);
    }
}
