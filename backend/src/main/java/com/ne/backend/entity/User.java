package com.ne.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ne.backend.enums.Role;
import com.ne.backend.enums.UserStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullNames;

    @Column(unique = true, nullable = false)
    private String email;

    /** Country code e.g. +250 */
    @Column(nullable = false)
    @Builder.Default
    private String countryCode = "+250";

    /** Local phone number without country code e.g. 788123456 */
    @Column(nullable = false)
    private String phoneNumber;

    @JsonIgnore
    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @CreationTimestamp
    private LocalDateTime createdAt;

    /** Convenience: returns the full international phone number. */
    @Transient
    public String getFullPhone() {
        return countryCode + phoneNumber;
    }
}
