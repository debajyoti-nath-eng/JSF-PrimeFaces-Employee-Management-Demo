package com.example.hr.service;

import java.util.Arrays;

/**
 * A rule of the application was broken, for example a duplicate e-mail address. The message is a resource
 * bundle key, so the page can show it in the user's language.
 */
public class BusinessException extends RuntimeException {

    private final String messageKey;
    private final transient Object[] params;

    public BusinessException(String messageKey, Object... params) {
        super(messageKey + " " + Arrays.toString(params));
        this.messageKey = messageKey;
        this.params = params.clone();
    }

    /** @return the key in {@code messages.properties} */
    public String getMessageKey() {
        return messageKey;
    }

    /** @return the parameters of the message */
    public Object[] getParams() {
        return params.clone();
    }
}
