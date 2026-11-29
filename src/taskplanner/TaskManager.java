package taskplanner;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;

/** Owns the collections and keeps them synchronized after every successful save. */
public final class TaskManager {
    private static final Comparator<Task> SCHEDULE_ORDER = Comparator.comparing(Task::priority)
            .thenComparing(Task::dueDate, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparingInt(Task::id);

    public enum Filter {
        ALL("All tasks"), PENDING("Pending"), COMPLETED("Completed"), OVERDUE("Overdue");

        private final String label;

        Filter(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final TaskFile file;
    private ArrayList<Task> tasks;
    private final HashMap<Integer, Task> tasksById = new HashMap<>();
    private final PriorityQueue<Task> pending = new PriorityQueue<>(SCHEDULE_ORDER);
    private int nextId;

    public TaskManager(Path path) throws IOException {
        file = new TaskFile(path);
        TaskFile.Contents contents = file.load();
        tasks = contents.tasks();
        nextId = contents.nextId();
        rebuildIndexes();
        if (tasksById.size() != tasks.size()) {
            throw new IOException("The task file contains duplicate IDs.");
        }
    }

    public Task findById(int id) {
        return tasksById.get(id);
    }

    public Task add(String title, String description, Priority priority, LocalDate dueDate) throws IOException {
        if (nextId == Integer.MAX_VALUE) {
            throw new IOException("No more task IDs are available.");
        }
        Task task = new Task(nextId, title, description, priority, dueDate, false);
        ArrayList<Task> updated = new ArrayList<>(tasks);
        updated.add(task);
        save(updated, nextId + 1);
        return task;
    }

    public void edit(int id, String title, String description, Priority priority, LocalDate dueDate)
            throws IOException {
        Task original = requireTask(id);
        replace(original, new Task(id, title, description, priority, dueDate, original.completed()));
    }

    public void setCompleted(int id, boolean completed) throws IOException {
        Task original = requireTask(id);
        replace(original, new Task(id, original.title(), original.description(), original.priority(),
                original.dueDate(), completed));
    }

    public void delete(int id) throws IOException {
        Task original = requireTask(id);
        ArrayList<Task> updated = new ArrayList<>(tasks);
        updated.remove(original);
        save(updated, nextId);
    }

    public List<Task> search(String query, Filter filter, LocalDate today) {
        String keyword = query.strip().toLowerCase(Locale.ROOT);
        ArrayList<Task> matches = new ArrayList<>();
        for (Task task : tasks) {
            boolean allowed = switch (filter) {
                case ALL -> true;
                case PENDING -> !task.completed();
                case COMPLETED -> task.completed();
                case OVERDUE -> task.isOverdue(today);
            };
            if (allowed && matchesKeyword(task, keyword)) {
                matches.add(task);
            }
        }
        return matches;
    }

    public List<Task> upcoming(int limit) {
        // A queue's iterator is not sorted. Poll a copy without removing pending tasks.
        PriorityQueue<Task> schedule = new PriorityQueue<>(pending);
        ArrayList<Task> upcoming = new ArrayList<>();
        while (!schedule.isEmpty() && upcoming.size() < limit) {
            upcoming.add(schedule.poll());
        }
        return upcoming;
    }

    public int totalCount() {
        return tasks.size();
    }

    public int pendingCount() {
        return pending.size();
    }

    public int overdueCount(LocalDate today) {
        int count = 0;
        for (Task task : pending) {
            if (task.isOverdue(today)) {
                count++;
            }
        }
        return count;
    }

    private static boolean matchesKeyword(Task task, String keyword) {
        String id = Integer.toString(task.id());
        return keyword.isEmpty() || id.equals(keyword) || ("#" + id).equals(keyword)
                || task.title().toLowerCase(Locale.ROOT).contains(keyword)
                || task.description().toLowerCase(Locale.ROOT).contains(keyword);
    }

    private Task requireTask(int id) {
        Task task = findById(id);
        if (task == null) {
            throw new IllegalArgumentException("Task #" + id + " could not be found.");
        }
        return task;
    }

    private void replace(Task original, Task replacement) throws IOException {
        ArrayList<Task> updated = new ArrayList<>(tasks);
        updated.set(updated.indexOf(original), replacement);
        save(updated, nextId);
    }

    private void save(ArrayList<Task> updated, int updatedNextId) throws IOException {
        // Commit to disk first. The visible state stays consistent if saving fails.
        file.save(updated, updatedNextId);
        tasks = updated;
        nextId = updatedNextId;
        rebuildIndexes();
    }

    private void rebuildIndexes() {
        tasksById.clear();
        pending.clear();
        for (Task task : tasks) {
            tasksById.put(task.id(), task);
            if (!task.completed()) {
                pending.add(task);
            }
        }
    }
}
