package com.example.hr.web.faces;

import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerFactory;

/** Installs {@link HrExceptionHandler}; registered in faces-config.xml. */
public class HrExceptionHandlerFactory extends ExceptionHandlerFactory {

    public HrExceptionHandlerFactory(ExceptionHandlerFactory wrapped) {
        super(wrapped);
    }

    @Override
    public ExceptionHandler getExceptionHandler() {
        return new HrExceptionHandler(getWrapped().getExceptionHandler());
    }
}
