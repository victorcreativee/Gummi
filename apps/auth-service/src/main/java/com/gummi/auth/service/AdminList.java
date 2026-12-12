package com.gummi.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Who runs Gummi: the emails in GUMMI_ADMIN_EMAILS. Nobody becomes an admin inside the app, so a
 * stolen Expert or Organization account can never grant itself the dashboard.
 */
@Component
public class AdminList {

    private final Set<String> emails;

    public AdminList(@Value("${gummi.admin-emails:}") String emails) {
        this.emails = Arrays.stream(emails.split(","))
                .map(email -> email.trim().toLowerCase(Locale.ROOT))
                .filter(email -> !email.isEmpty())
                .collect(Collectors.toSet());
    }

    /** Long enough that guessing it is hopeless, since this account can act on everyone. */
    public static final int ADMIN_PASSWORD_MIN = 12;

    public void requireStrongPassword(String email, String password) {
        if (isAdmin(email) && (password == null || password.length() < ADMIN_PASSWORD_MIN)) {
            throw new IllegalArgumentException("Admin passwords need at least " + ADMIN_PASSWORD_MIN + " characters.");
        }
    }

    public boolean isAdmin(String email) {
        return email != null && emails.contains(email.toLowerCase(Locale.ROOT));
    }
}
