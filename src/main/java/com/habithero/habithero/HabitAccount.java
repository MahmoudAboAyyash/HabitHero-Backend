package com.habithero.habithero;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
class HabitAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String username;

    @Column(nullable = false, length = 128)
    private String passwordHash;

    protected HabitAccount() {
    }

    HabitAccount(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
    }

    Long id() { return id; }
    String username() { return username; }
    String passwordHash() { return passwordHash; }
}
