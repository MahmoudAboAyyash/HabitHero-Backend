package com.habithero.habithero;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.time.Instant;

@Entity
class HabitSession {

    @Id
    @Column(length = 64)
    private String tokenHash;

    @ManyToOne(optional = false)
    private HabitAccount account;

    @Column(nullable = false)
    private Instant expiresAt;

    protected HabitSession() {
    }

    HabitSession(String tokenHash, HabitAccount account, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.account = account;
        this.expiresAt = expiresAt;
    }

    HabitAccount account() { return account; }
}
