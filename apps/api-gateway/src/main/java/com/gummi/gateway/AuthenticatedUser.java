package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;

/** The caller as proven by their token. Set by {@link AuthInterceptor}. */
public record AuthenticatedUser(String userId, String role, String name, boolean admin, String email) {

    static final String ATTRIBUTE = "gummi.authenticatedUser";

    public static AuthenticatedUser from(HttpServletRequest request) {
        Object user = request.getAttribute(ATTRIBUTE);
        if (user instanceof AuthenticatedUser authenticated) {
            return authenticated;
        }
        throw new IllegalStateException("Request reached a protected route without authentication");
    }
}
