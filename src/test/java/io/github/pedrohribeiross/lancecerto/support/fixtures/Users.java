package io.github.pedrohribeiross.lancecerto.support.fixtures;

import io.github.pedrohribeiross.lancecerto.user.User;

public final class Users {

    public static final String KNOWN_PASSWORD = "KnownPass123";
    public static final String KNOWN_PASSWORD_HASH = "$2a$10$bvolbO8GH8N1d.USuuNYV.fZmXggZOay5e9eP95dDGulIRBGGJjGC";

    private Users() {
    }

    public static User bidder(String email) {
        return User.newBidder("John Doe", email, "hash-fake");
    }

    public static User bidder(String email, String passwordHash) {
        return User.newBidder("John Doe", email, passwordHash);
    }
}
