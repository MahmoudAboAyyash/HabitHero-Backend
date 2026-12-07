package com.habithero.habithero;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

interface HabitSessionRepository extends JpaRepository<HabitSession, String> {
    Optional<HabitSession> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    @Modifying
    @Query("delete from HabitSession s where s.expiresAt <= :now")
    void removeExpired(Instant now);
}
