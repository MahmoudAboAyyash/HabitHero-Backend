package com.habithero.habithero;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/api/habits")
@CrossOrigin(origins = "${app.frontend-origin:https://habithero-frontend.onrender.com}")
public class HabitController {

    private static final ZoneId TRACKING_ZONE = ZoneId.of("Europe/Berlin");
    private final HabitRepository habits;
    private final HabitAuth auth;

    public HabitController(HabitRepository habits, HabitAuth auth) {
        this.habits = habits;
        this.auth = auth;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<HabitView>> getHabits(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        var list = habits.findAllByOwnerIdOrderById(auth.ownerId(authorization)).stream()
                .map(HabitView::from)
                .toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(list);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public HabitView createHabit(@RequestBody HabitDetails request,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        HabitDetails details = request.validated();
        var habit = new Habit(details.name(), details.description(), details.targetPerWeek(), true,
                auth.ownerId(authorization));
        return HabitView.from(habits.save(habit));
    }

    @PutMapping("/{id}")
    @Transactional
    public HabitView updateHabit(@PathVariable Long id, @RequestBody HabitDetails request,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        HabitDetails details = request.validated();
        Habit habit = ownedHabit(id, authorization);
        habit.updateDetails(details.name(), details.description(), details.targetPerWeek());
        return HabitView.from(habit);
    }

    @PutMapping("/{id}/completions/{date}")
    @Transactional
    public HabitView updateCompletion(@PathVariable Long id, @PathVariable LocalDate date,
            @RequestBody Completion request,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        if (!date.equals(LocalDate.now(TRACKING_ZONE)) || request.completed() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Habit habit = ownedHabit(id, authorization);
        habit.setCompleted(date, request.completed());
        return HabitView.from(habit);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteHabit(@PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        habits.findByIdAndOwnerId(id, auth.ownerId(authorization)).ifPresent(habits::delete);
    }

    private Habit ownedHabit(Long id, String authorization) {
        return habits.findByIdAndOwnerId(id, auth.ownerId(authorization))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public record HabitDetails(String name, String description, int targetPerWeek) {

        private HabitDetails validated() {
            String trimmedName = name == null ? "" : name.strip();
            String trimmedDescription = description == null ? "" : description.strip();
            if (trimmedName.isBlank() || trimmedName.length() > 100 || trimmedDescription.length() > 255
                    || targetPerWeek < 1 || targetPerWeek > 7) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            }
            return new HabitDetails(trimmedName, trimmedDescription, targetPerWeek);
        }
    }

    public record Completion(Boolean completed) {
    }

    public record HabitView(Long id, String name, String description, int targetPerWeek,
            boolean active, List<LocalDate> completedDates) {

        private static HabitView from(Habit habit) {
            return new HabitView(habit.getId(), habit.getName(), habit.getDescription(),
                    habit.getTargetPerWeek(), habit.isActive(), habit.getCompletedDates().stream().sorted().toList());
        }
    }
}
