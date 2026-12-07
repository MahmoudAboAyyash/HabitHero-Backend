package com.habithero.habithero;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface HabitRepository extends JpaRepository<Habit, Long> {

    @EntityGraph(attributePaths = "completedDates")
    List<Habit> findAllByOwnerIdOrderById(Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Habit> findByIdAndOwnerId(Long id, Long ownerId);
}
