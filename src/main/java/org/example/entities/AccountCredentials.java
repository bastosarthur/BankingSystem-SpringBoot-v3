package org.example.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.example.enums.Role;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "account_credentials", schema = "banking")
public class AccountCredentials {

    @Id
    @Column(name = "account", nullable = false, updatable = false, unique = true)
    private Long customerId;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "role", nullable = false)
    private Role role;

    @Column(name = "password", nullable = false)
    private String hashedPassword;

    @Generated(event = EventType.INSERT)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected AccountCredentials() {}

    public AccountCredentials(Long customerId, String hashedPassword, Role role) {
        this.customerId = customerId;
        this.hashedPassword = hashedPassword;
        this.role = role;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long newCustomerId) {
        this.customerId = newCustomerId;
    }

    public String getHashedPassword() {
        return hashedPassword;
    }

    public void setHashedPassword(String newHashedPassword) {
        this.hashedPassword = newHashedPassword;
    }
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime newUpdatedAt) {
        this.updatedAt = newUpdatedAt;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role newRole) {
        this.role = newRole;
    }
}
