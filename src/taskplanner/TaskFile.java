package taskplanner;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Reads and writes the application's local text file as UTF-8 Java properties. */
final class TaskFile {
    private final Path path;

    TaskFile(Path path) {
        this.path = path.toAbsolutePath().normalize();
    }

    record Contents(ArrayList<Task> tasks, int nextId) { }

    Contents load() throws IOException {
        Properties properties = new Properties();
        try (Reader input = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(input);
        } catch (NoSuchFileException missingFile) {
            return new Contents(new ArrayList<>(), 1);
        } catch (IllegalArgumentException invalidProperties) {
            throw new IOException("The task file contains invalid text.", invalidProperties);
        }

        try {
            if (!"1".equals(properties.getProperty("version"))) {
                throw new IllegalArgumentException("Unknown file version.");
            }
            int count = Integer.parseInt(required(properties, "count"));
            int nextId = Integer.parseInt(required(properties, "nextId"));
            if (count < 0 || nextId < 1) {
                throw new IllegalArgumentException("Invalid task count or next ID.");
            }

            ArrayList<Task> tasks = new ArrayList<>();
            for (int index = 0; index < count; index++) {
                String prefix = "task." + index + ".";
                int id = Integer.parseInt(required(properties, prefix + "id"));
                String title = required(properties, prefix + "title");
                String description = required(properties, prefix + "description");
                Priority priority = Priority.valueOf(required(properties, prefix + "priority"));
                String date = required(properties, prefix + "dueDate");
                String completed = required(properties, prefix + "completed");
                if (id >= nextId || (!completed.equals("true") && !completed.equals("false"))) {
                    throw new IllegalArgumentException("Invalid task ID or completion state.");
                }
                tasks.add(new Task(id, title, description, priority,
                        date.isEmpty() ? null : LocalDate.parse(date), Boolean.parseBoolean(completed)));
            }
            return new Contents(tasks, nextId);
        } catch (IllegalArgumentException | DateTimeException invalidTask) {
            throw new IOException("The task file contains invalid data.", invalidTask);
        }
    }

    void save(List<Task> tasks, int nextId) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("version", "1");
        properties.setProperty("count", Integer.toString(tasks.size()));
        properties.setProperty("nextId", Integer.toString(nextId));
        for (int index = 0; index < tasks.size(); index++) {
            Task task = tasks.get(index);
            String prefix = "task." + index + ".";
            properties.setProperty(prefix + "id", Integer.toString(task.id()));
            properties.setProperty(prefix + "title", task.title());
            properties.setProperty(prefix + "description", task.description());
            properties.setProperty(prefix + "priority", task.priority().name());
            properties.setProperty(prefix + "dueDate", task.dueDate() == null ? "" : task.dueDate().toString());
            properties.setProperty(prefix + "completed", Boolean.toString(task.completed()));
        }

        // Write to a sibling file first so a failed write cannot truncate the saved tasks.
        Path directory = path.getParent();
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "task-planner-", ".tmp");
        try {
            try (Writer output = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                properties.store(output, "Task Planner data");
            }
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException failure) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing property " + key);
        }
        return value;
    }
}
