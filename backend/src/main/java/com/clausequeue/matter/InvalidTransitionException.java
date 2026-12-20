package com.clausequeue.matter;

/** Thrown when a state transition is not allowed from the matter's current state. */
public class InvalidTransitionException extends RuntimeException {

    public InvalidTransitionException(String message) {
        super(message);
    }
}
