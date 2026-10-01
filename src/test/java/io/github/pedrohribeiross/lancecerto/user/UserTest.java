package io.github.pedrohribeiross.lancecerto.user;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Nested
    class newBidder {

        @Test
        @DisplayName("Should create a user with the BIDDER role and PENDING qualification status")
        void shouldCreateUserWithBidderRoleAndPendingQualificationStatus() {
            User user = User.newBidder("John Doe", "john.doe@email.com", "hash-fake");

            assertThat(user.getRole()).isEqualTo(UserRole.BIDDER);
            assertThat(user.getQualificationStatus()).isEqualTo(UserQualificationStatus.PENDING);
            assertThat(user.getName()).isEqualTo("John Doe");
            assertThat(user.getEmail()).isEqualTo("john.doe@email.com");
            assertThat(user.getPassword()).isEqualTo("hash-fake");
        }
    }
}