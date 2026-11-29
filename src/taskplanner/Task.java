package taskplanner;

import java.time.LocalDate;
import java.util.Objects;

/** A record is an immutable data class. Editing a task creates a replacement with the same ID. */
public record Task(int id, String title, String description, Priority priority,
                   LocalDate dueDate, boolean completed) {

    public Task {
        if (id < 1) {
            throw new IllegalArgumentException("Task IDs must be positive.");
        }
        title = Objects.requireNonNull(title).strip();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("Enter a task title.");
        }
        description = Objects.requireNonNull(description).strip();
        Objects.requireNonNull(priority);
    }

    public boolean isOverdue(LocalDate today) {
        return !completed && dueDate != null && dueDate.isBefore(today);
    }
}
