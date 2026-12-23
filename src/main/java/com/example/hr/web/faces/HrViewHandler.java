package com.example.hr.web.faces;

import com.example.hr.web.beans.LocaleBean;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.faces.application.ViewHandler;
import jakarta.faces.application.ViewHandlerWrapper;
import jakarta.faces.context.FacesContext;

import java.util.Locale;

/**
 * Gives every new view the session's language from the start.
 *
 * <p>{@code <f:view locale="...">} in the template sets the locale only when the page is rendered. Messages created
 * earlier in the lifecycle, for example by a view action, would otherwise use the browser's language. Registered in
 * {@code faces-config.xml}.
 */
public class HrViewHandler extends ViewHandlerWrapper {

    public HrViewHandler(ViewHandler wrapped) {
        super(wrapped);
    }

    @Override
    public Locale calculateLocale(FacesContext context) {
        return CDI.current().select(LocaleBean.class).get().getLocale();
    }
}
