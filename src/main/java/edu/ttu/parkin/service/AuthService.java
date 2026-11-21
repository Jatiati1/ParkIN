package edu.ttu.parkin.service;

/** Session-entry boundary. A production provider must perform real authentication. */
public interface AuthService {
    /** Returns the normalized identity, or throws IllegalArgumentException for invalid input. */
    String signIn(String email);
}
