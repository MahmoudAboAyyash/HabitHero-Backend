package com.habithero.habithero;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Habit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String description;
    private int targetPerWeek;
    private boolean active;

    protected Habit() {
    }

    public Habit(String name, String description, int targetPerWeek, boolean active) {
        this.name = name;
        this.description = description;
        this.targetPerWeek = targetPerWeek;
        this.active = active;
    }

    public void updateDetails(String name, String description, int targetPerWeek) {
        this.name = name;
        this.description = description;
        this.targetPerWeek = targetPerWeek;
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
