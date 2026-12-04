package vn.edu.vju.lms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import vn.edu.vju.lms.security.Role;

@Entity
@Table(name = "user_accounts")
@Getter
@Setter
public class UserAccount {

    @Id
    @Column(length = 50)
    private String id;

    private String name;

    private String email;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private Role role;

    private String unit;

    private String major;

    private String passwordHash;

    private boolean active = true;

    private boolean mustChange;

    private Instant createdAt;

    private Instant lastLoginAt;
}
