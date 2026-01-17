package com.lazydev.program.repository;

public class ProgramNotFoundException extends RuntimeException {
    public ProgramNotFoundException(Long id) {
        super(String.format("Program with id [%s] is not found", id));
    }
}
