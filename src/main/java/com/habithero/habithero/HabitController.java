package com.habithero.habithero;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/habits")
@CrossOrigin(origins = "${app.frontend-origin:https://habithero-frontend.onrender.com}")
public class HabitController {

    private final HabitRepository habits;

    public HabitController(HabitRepository habits) {
        this.habits = habits;
    }

    @GetMapping
    public List<Habit> getHabits() {
        return habits.findAll(Sort.by("id"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Habit createHabit(@RequestBody CreateHabitRequest request) {
        Habit details = validatedDetails(request);
        return habits.save(details);
    }

    @PutMapping("/{id}")
    @Transactional
    public Habit updateHabit(@PathVariable Long id, @RequestBody CreateHabitRequest request) {
        Habit details = validatedDetails(request);
        Habit habit = habits.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        habit.updateDetails(details.getName(), details.getDescription(), details.getTargetPerWeek());
        return habit;
    }

    private Habit validatedDetails(CreateHabitRequest request) {
        String name = request.name() == null ? "" : request.name().strip();
        String description = request.description() == null ? "" : request.description().strip();
        if (name.isBlank() || name.length() > 100 || description.length() > 255
                || request.targetPerWeek() < 1 || request.targetPerWeek() > 7) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid habit details");
        }

        return new Habit(name, description, request.targetPerWeek(), true);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHabit(@PathVariable Long id) {
        habits.deleteById(id);
    }

    public record CreateHabitRequest(String name, String description, int targetPerWeek) {
    }
}
