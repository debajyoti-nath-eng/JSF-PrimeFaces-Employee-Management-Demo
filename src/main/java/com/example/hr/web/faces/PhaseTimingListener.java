package com.example.hr.web.faces;

import jakarta.faces.event.PhaseEvent;
import jakarta.faces.event.PhaseId;
import jakarta.faces.event.PhaseListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * A {@link PhaseListener} (registered in faces-config.xml) that times each of the six lifecycle phases and logs
 * them at DEBUG. Set {@code com.example.hr.web.faces} to DEBUG in log4j2.xml to see output such as
 * {@code /employees.xhtml RESTORE_VIEW 2 ms, ..., RENDER_RESPONSE 31 ms}.
 *
 * <p>It also counts the phases a request ran: AJAX requests that fail validation skip
 * {@code UPDATE_MODEL_VALUES} and {@code INVOKE_APPLICATION}, which this makes visible.
 */
public class PhaseTimingListener implements PhaseListener {

    private static final Logger LOG = LoggerFactory.getLogger(PhaseTimingListener.class);
    private static final String START = PhaseTimingListener.class.getName() + ".start";
    private static final String TRACE = PhaseTimingListener.class.getName() + ".trace";

    @Override
    public PhaseId getPhaseId() {
        return PhaseId.ANY_PHASE;
    }

    @Override
    public void beforePhase(PhaseEvent event) {
        event.getFacesContext().getAttributes().put(START, System.nanoTime());
    }

    @Override
    public void afterPhase(PhaseEvent event) {
        Map<Object, Object> attributes = event.getFacesContext().getAttributes();
        Object start = attributes.get(START);
        if (!(start instanceof Long started)) {
            return;
        }
        long ms = (System.nanoTime() - started) / 1_000_000;
        String trace = (attributes.get(TRACE) instanceof String s ? s + ", " : "") + event.getPhaseId() + " " + ms + " ms";
        attributes.put(TRACE, trace);
        if (event.getPhaseId() == PhaseId.RENDER_RESPONSE || event.getFacesContext().getResponseComplete()) {
            if (LOG.isDebugEnabled()) {
                String view = event.getFacesContext().getViewRoot() == null ? "?" : event.getFacesContext().getViewRoot().getViewId();
                LOG.debug("{} {}", view, trace);
            }
        }
    }
}
