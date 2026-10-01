package io.github.pedrohribeiross.lancecerto.support.fixtures;

import io.github.pedrohribeiross.lancecerto.user.User;

public final class Users {

    private Users() {
    }

    public static User bidder(String email) {
        return User.newBidder("John Doe", email, "hash-fake");
    }
}
