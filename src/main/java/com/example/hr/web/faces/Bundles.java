package com.example.hr.web.faces;

import jakarta.faces.context.FacesContext;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Looks up texts in the application's resource bundle ({@code com.example.hr.i18n.messages}, available in pages
 * as {@code #{msg['key']}}) for the locale of the current view.
 */
public final class Bundles {

    /** Base name of the resource bundle, also declared in faces-config.xml. */
    public static final String MESSAGES = "com.example.hr.i18n.messages";

    private Bundles() {
    }

    /** @return the locale of the current view, or English outside a Faces request */
    public static Locale locale() {
        FacesContext ctx = FacesContext.getCurrentInstance();
        if (ctx != null && ctx.getViewRoot() != null) {
            return ctx.getViewRoot().getLocale();
        }
        return Locale.ENGLISH;
    }

    /**
     * @param key    the key
     * @param params {@link MessageFormat} parameters
     * @return the formatted text, or the key itself if it is missing
     */
    public static String text(String key, Object... params) {
        return text(locale(), key, params);
    }

    /** As {@link #text(String, Object...)}, for the given locale. */
    public static String text(Locale locale, String key, Object... params) {
        try {
            String pattern = ResourceBundle.getBundle(MESSAGES, locale).getString(key);
            return params.length == 0 ? pattern : new MessageFormat(pattern, locale).format(params);
        } catch (MissingResourceException e) {
            return key;
        }
    }
}
