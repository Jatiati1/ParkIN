package edu.ttu.parkin.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DemoAuthServiceTest {
    private final AuthService service = new DemoAuthService();

    @Test
    void acceptsAndNormalizesDemoIdentity() {
        assertEquals("some.user@ttu.edu", service.signIn("  Some.User@TTU.EDU  "));
    }

    @Test
    void enforcesTheEmailLocalPartLengthBoundary() {
        String longestValid = "a".repeat(64) + "@ttu.edu";
        assertEquals(longestValid, service.signIn(longestValid));
        assertThrows(IllegalArgumentException.class,
                () -> service.signIn("a".repeat(65) + "@ttu.edu"));
    }

    @Test
    void rejectsMissingMalformedAndNonTtuAddresses() {
        for (String email : new String[]{"", " ", "@ttu.edu", "some.user@gmail.com", "some user@ttu.edu",
                "some.user@ttu.edu.example.com", "a..b@ttu.edu", "a@b@ttu.edu", "a.\n@ttu.edu"}) {
            assertThrows(IllegalArgumentException.class, () -> service.signIn(email), email);
        }
        assertThrows(IllegalArgumentException.class, () -> service.signIn(null));
    }
}
