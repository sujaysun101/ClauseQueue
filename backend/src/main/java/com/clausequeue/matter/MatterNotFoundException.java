package com.clausequeue.matter;

public class MatterNotFoundException extends RuntimeException {

    public MatterNotFoundException(Long id) {
        super("No matter with id " + id);
    }
}
