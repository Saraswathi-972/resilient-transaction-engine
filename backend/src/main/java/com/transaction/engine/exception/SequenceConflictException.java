package com.transaction.engine.exception;

public class SequenceConflictException extends RuntimeException {

    public SequenceConflictException(String message) {
        super(message);
    }
}