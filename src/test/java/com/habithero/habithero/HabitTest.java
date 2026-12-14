package com.habithero.habithero;

import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Prüft die Regeln für den Verlauf einer Gewohnheit ohne Server oder Datenbank. */
class HabitTest {
    private final Habit habit = new Habit("Read", "", 2, true, 1L);
    private final LocalDate monday = LocalDate.of(2026, 12, 14);

    /** Eine Änderung des Wochenziels auf vier muss den bereits abgehakten Montag erhalten. */
    @Test
    void editingTheGoalPreservesHistory() {
        // Arrange – Der Montag ist bereits erledigt.
        habit.setCompleted(monday, true);
        // Act – Beim Bearbeiten ändern sich Name, Beschreibung und Ziel.
        habit.updateDetails("Study", "Java", 4);
        // Assert – Das neue Ziel gilt und der Montag bleibt im Verlauf.
        assertEquals(4, habit.getTargetPerWeek());
        assertEquals(Set.of(monday), habit.getCompletedDates());
    }

    /** Auch bei zweimaligem Rückgängigmachen am Montag muss der Dienstag erledigt bleiben. */
    @Test
    void undoOnlyAffectsTheChosenDay() {
        habit.setCompleted(monday, true);
        habit.setCompleted(monday.plusDays(1), true);
        habit.setCompleted(monday, false);
        habit.setCompleted(monday, false);
        assertEquals(Set.of(monday.plusDays(1)), habit.getCompletedDates());
    }

    /** Änderungen an der zurückgegebenen Datumsmenge müssen eine Ausnahme auslösen. */
    @Test
    void callersCannotChangeHistoryThroughTheGetter() {
        assertThrows(UnsupportedOperationException.class, () -> habit.getCompletedDates().add(monday));
    }
}
