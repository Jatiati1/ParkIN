package edu.ttu.parkin.service;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Accepts a TTU-shaped email for a local demo session only. This does not prove
 * identity, contact Microsoft or TTU, request a password, or create an account.
 */
public final class DemoAuthService implements AuthService {
    private static final Pattern TTU_EMAIL = Pattern.compile(
            "[a-z0-9](?:[a-z0-9._+\\-]*[a-z0-9])?@ttu\\.edu");

    @Override
    public String signIn(String email) {
        String normalized = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        if (normalized.length() > 254 || normalized.indexOf('@') > 64 || normalized.contains("..")
                || !TTU_EMAIL.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Enter a valid TTU email, such as some.user@ttu.edu.");
        }
        return normalized;
    }
}
