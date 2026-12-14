package com.habithero.habithero;

import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HabitTest {
    private final Habit habit = new Habit("Read", "", 2, true, 1L);
    private final LocalDate monday = LocalDate.of(2026, 12, 14);

    @Test
    void editingTheGoalPreservesHistory() {
        habit.setCompleted(monday, true);
        habit.updateDetails("Study", "Java", 4);
        assertEquals(4, habit.getTargetPerWeek());
        assertEquals(Set.of(monday), habit.getCompletedDates());
    }

    @Test
    void undoOnlyAffectsTheChosenDay() {
        habit.setCompleted(monday, true);
        habit.setCompleted(monday.plusDays(1), true);
        habit.setCompleted(monday, false);
        habit.setCompleted(monday, false);
        assertEquals(Set.of(monday.plusDays(1)), habit.getCompletedDates());
    }

    @Test
    void callersCannotChangeHistoryThroughTheGetter() {
        assertThrows(UnsupportedOperationException.class, () -> habit.getCompletedDates().add(monday));
    }
}
