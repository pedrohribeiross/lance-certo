package io.github.pedrohribeiross.lancecerto.user;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "email", nullable = false, length = 150, unique = true)
    private String email;

    @ToString.Exclude
    @Column(name = "password", nullable = false, length = 60)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "qualification_status", nullable = false)
    private UserQualificationStatus qualificationStatus = UserQualificationStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private UserRole role = UserRole.BIDDER;

    private User(String name, String email, String passwordHash,
                 UserRole role, UserQualificationStatus qualificationStatus) {
        this.name = name;
        this.email = email;
        this.password = passwordHash;
        this.role = role;
        this.qualificationStatus = qualificationStatus;
    }

    // Mantém static para não precisar instancia-lo. Um método estático pertence à classe, não a uma instância, então pode ser chamado sem ter um objeto antes.
    public static User newBidder(String name, String email, String passwordHash) {
        return new User(name, email, passwordHash, UserRole.BIDDER, UserQualificationStatus.PENDING);
    }
}
