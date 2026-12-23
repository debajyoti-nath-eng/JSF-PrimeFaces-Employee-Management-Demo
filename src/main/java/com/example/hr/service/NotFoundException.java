package com.example.hr.service;

/** Thrown when an entity with the given id does not exist. The exception handler shows the 404 page. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String entity, Object id) {
        super(entity + " " + id + " not found");
    }
}
