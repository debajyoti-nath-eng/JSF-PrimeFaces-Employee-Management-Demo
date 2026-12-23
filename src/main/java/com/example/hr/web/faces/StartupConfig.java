package com.example.hr.web.faces;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Initialized;
import jakarta.enterprise.event.Observes;
import org.omnifaces.util.Messages;

/**
 * Application start-up: tells OmniFaces' {@link Messages} utility to treat message texts as resource bundle keys,
 * so beans can write {@code Messages.addGlobalInfo("employee.created", name)} and the user sees the text in
 * their language.
 */
@ApplicationScoped
public class StartupConfig {

    void onStart(@Observes @Initialized(ApplicationScoped.class) Object event) {
        Messages.setResolver((message, params) -> Bundles.text(message, params));
    }
}
