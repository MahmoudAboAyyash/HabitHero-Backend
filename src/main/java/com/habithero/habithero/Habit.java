package com.habithero.habithero;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
public class Habit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String description;
    private int targetPerWeek;
    private boolean active;
    private Long ownerId;

    @ElementCollection
    @CollectionTable(name = "habit_completion", joinColumns = @JoinColumn(name = "habit_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"habit_id", "completed_on"}))
    @Column(name = "completed_on", nullable = false)
    private Set<LocalDate> completedDates = new HashSet<>();

    protected Habit() {
    }

    public Habit(String name, String description, int targetPerWeek, boolean active, Long ownerId) {
        this.name = name;
        this.description = description;
        this.targetPerWeek = targetPerWeek;
        this.active = active;
        this.ownerId = ownerId;
    }

    public void updateDetails(String name, String description, int targetPerWeek) {
        this.name = name;
        this.description = description;
        this.targetPerWeek = targetPerWeek;
    }

    public void setCompleted(LocalDate date, boolean completed) {
        if (completed) {
            completedDates.add(date);
        } else {
            completedDates.remove(date);
        }
    }

    public Set<LocalDate> getCompletedDates() {
        return Set.copyOf(completedDates);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getTargetPerWeek() {
        return targetPerWeek;
    }

    public boolean isActive() {
        return active;
    }
}
