package com.example.hr.web.beans;

import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import org.omnifaces.util.Faces;

import java.io.IOException;
import java.io.Serializable;
import java.util.List;
import java.util.Locale;

/**
 * {@code @SessionScoped}: the user's language for the whole session. The template binds
 * {@code <f:view locale="#{localeBean.locale}">} to it, and the language menu changes it with {@code f:ajax}.
 */
@Named
@SessionScoped
public class LocaleBean implements Serializable {

    /** The languages offered, in menu order; the resource bundles exist for each. */
    public static final List<Locale> SUPPORTED = List.of(Locale.ENGLISH, Locale.FRENCH, Locale.GERMAN);

    private Locale locale;

    /** @return the chosen locale, or the best match of the browser's preferred languages */
    public Locale getLocale() {
        if (locale == null) {
            FacesContext ctx = FacesContext.getCurrentInstance();
            locale = ctx == null ? Locale.ENGLISH : bestMatch(ctx.getExternalContext().getRequestLocales());
        }
        return locale;
    }

    static Locale bestMatch(java.util.Iterator<Locale> preferred) {
        while (preferred != null && preferred.hasNext()) {
            String language = preferred.next().getLanguage();
            for (Locale supported : SUPPORTED) {
                if (supported.getLanguage().equals(language)) {
                    return supported;
                }
            }
        }
        return Locale.ENGLISH;
    }

    /** @return the language code, for the menu */
    public String getLanguage() {
        return getLocale().getLanguage();
    }

    /** @param language a language code; unsupported ones are ignored */
    public void setLanguage(String language) {
        SUPPORTED.stream().filter(l -> l.getLanguage().equals(language)).findFirst().ifPresent(l -> locale = l);
    }

    /** @return the languages offered */
    public List<Locale> getSupported() {
        return SUPPORTED;
    }

    /** @return the language's own name, capitalised: "English", "Français", "Deutsch" */
    public String displayName(Locale language) {
        String name = language.getDisplayLanguage(language);
        return name.isEmpty() ? language.getLanguage() : name.substring(0, 1).toUpperCase(language) + name.substring(1);
    }

    /** AJAX listener of the language menu: reloads the page (with its query string) in the new language. */
    public void changed() throws IOException {
        Faces.refreshWithQueryString();
    }
}
