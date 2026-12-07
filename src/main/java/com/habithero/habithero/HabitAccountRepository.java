package com.habithero.habithero;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface HabitAccountRepository extends JpaRepository<HabitAccount, Long> {
    Optional<HabitAccount> findByUsername(String username);
}
