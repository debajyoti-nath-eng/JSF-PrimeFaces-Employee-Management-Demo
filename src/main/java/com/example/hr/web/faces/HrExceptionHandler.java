package com.example.hr.web.faces;

import com.example.hr.service.NotFoundException;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.faces.FacesException;
import jakarta.faces.application.ProtectedViewException;
import jakarta.faces.application.ViewExpiredException;
import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerWrapper;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.ExceptionQueuedEvent;
import jakarta.servlet.http.HttpServletResponse;
import org.omnifaces.util.Exceptions;
import org.omnifaces.util.Messages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Iterator;
import java.util.UUID;

/**
 * Custom {@link ExceptionHandler}: turns exceptions thrown anywhere in the Faces lifecycle into friendly pages,
 * for normal and AJAX requests alike.
 *
 * <ul>
 *   <li>{@link ViewExpiredException} (session timed out, or a stale form): redirect to the same page with a
 *       flash message.</li>
 *   <li>{@link ContextNotActiveException} (for example a Faces Flow page opened by URL, outside its flow):
 *       redirect to the dashboard with a message.</li>
 *   <li>{@link ProtectedViewException} (a protected view opened without its CSRF token): 403 page.</li>
 *   <li>{@link NotFoundException}: 404 page.</li>
 *   <li>Anything else: 500 page that shows an error id, which is also in the log next to the stack trace.</li>
 * </ul>
 * OmniFaces' {@code Exceptions.unwrap} removes the {@link FacesException} and EL wrappers first.
 */
public class HrExceptionHandler extends ExceptionHandlerWrapper {

    private static final Logger LOG = LoggerFactory.getLogger(HrExceptionHandler.class);

    public HrExceptionHandler(ExceptionHandler wrapped) {
        super(wrapped);
    }

    @Override
    public void handle() {
        FacesContext ctx = FacesContext.getCurrentInstance();
        Iterator<ExceptionQueuedEvent> events = getUnhandledExceptionQueuedEvents().iterator();
        if (ctx != null && events.hasNext()) {
            Throwable thrown = events.next().getContext().getException();
            Throwable cause = Exceptions.unwrap(thrown);
            try {
                if (!ctx.getExternalContext().isResponseCommitted()) {
                    handle(ctx, thrown, cause);
                    // one exception per request is shown; the others are only logged
                    while (events.hasNext()) {
                        LOG.warn("Further exception in the same request", events.next().getContext().getException());
                        events.remove();
                    }
                    events = getUnhandledExceptionQueuedEvents().iterator();
                    while (events.hasNext()) {
                        events.next();
                        events.remove();
                    }
                }
            } catch (IOException e) {
                LOG.error("Could not render the error page", e);
            }
        }
        getWrapped().handle();
    }

    private void handle(FacesContext ctx, Throwable thrown, Throwable cause) throws IOException {
        ExternalContext ext = ctx.getExternalContext();
        if (cause instanceof ViewExpiredException expired) {
            LOG.info("View expired: {}", expired.getViewId());
            ext.getFlash().setKeepMessages(true);
            Messages.addGlobalWarn("error.viewExpired");
            ext.redirect(ext.getRequestContextPath() + expired.getViewId());
        } else if (cause instanceof ContextNotActiveException) {
            // typically a Faces Flow page opened by URL without entering the flow: start it properly instead
            LOG.info("Scope not active ({}), redirecting to the dashboard", ext.getRequestServletPath());
            // this happens while the page is rendered, too late for the flash: the dashboard shows the notice
            ext.redirect(ext.getRequestContextPath() + "/dashboard.xhtml?notice=flowNotActive");
        } else if (cause instanceof ProtectedViewException) {
            LOG.warn("Protected view requested without a valid token: {}", ext.getRequestServletPath());
            render(ctx, HttpServletResponse.SC_FORBIDDEN, "/error/forbidden.xhtml", null);
        } else if (cause instanceof NotFoundException) {
            LOG.info("{}", cause.getMessage());
            render(ctx, HttpServletResponse.SC_NOT_FOUND, "/error/not-found.xhtml", null);
        } else {
            String errorId = UUID.randomUUID().toString().substring(0, 8);
            LOG.error("Unexpected error {}", errorId, thrown);
            render(ctx, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "/error/error.xhtml", errorId);
        }
        ctx.responseComplete();
    }

    /** Renders an error page as the response to this request (also for AJAX: the whole page is replaced). */
    private static void render(FacesContext ctx, int status, String viewId, String errorId) throws IOException {
        ExternalContext ext = ctx.getExternalContext();
        ext.getRequestMap().put("errorId", errorId);
        if (ctx.getPartialViewContext().isAjaxRequest()) {
            // a partial response cannot carry an error status: let the browser load the page with a GET
            ext.redirect(ext.getRequestContextPath() + viewId + (errorId == null ? "" : "?id=" + errorId));
            return;
        }
        ext.responseReset();
        ext.setResponseStatus(status);
        var viewHandler = ctx.getApplication().getViewHandler();
        var view = viewHandler.createView(ctx, viewId);
        ctx.setViewRoot(view);
        ctx.getPartialViewContext().setRenderAll(true);
        viewHandler.renderView(ctx, view);
    }
}
