package taskplanner;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        if (args.length > 1) {
            System.err.println("Usage: java -cp out taskplanner.Main [task-data-file]");
            return;
        }
        Path dataFile = args.length == 1 ? Path.of(args[0])
                : Path.of(System.getProperty("user.home"), ".task-planner", "tasks.properties");
        SwingUtilities.invokeLater(() -> open(dataFile.toAbsolutePath().normalize()));
    }

    private static void open(Path dataFile) {
        FileChannel lock = null;
        try {
            Path directory = dataFile.getParent();
            if (directory == null) {
                throw new IOException("Choose a file inside a directory.");
            }
            Files.createDirectories(directory);
            Path lockFile = directory.resolve(dataFile.getFileName() + ".lock");
            // Keep the channel open for the window's lifetime to prevent competing saves.
            lock = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            if (lock.tryLock() == null) {
                throw new IOException("Task Planner is already open for this data file.");
            }
            showWindow(new TaskManager(dataFile), lock);
        } catch (IOException failure) {
            closeLock(lock);
            JOptionPane.showMessageDialog(null, "Could not open the task file.\n" + dataFile + "\n"
                    + failure.getMessage(), "Task Planner", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void showWindow(TaskManager manager, FileChannel lock) {
        TaskDashboard dashboard = new TaskDashboard(manager);
        JFrame frame = new JFrame("Task Planner");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setContentPane(dashboard);
        frame.setMinimumSize(new Dimension(900, 635));
        frame.pack();
        frame.setLocationRelativeTo(null);

        Timer dateCheck = new Timer(60_000, event -> dashboard.refreshDate());
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                dateCheck.stop();
                closeLock(lock);
            }
        });
        frame.setVisible(true);
        dateCheck.start();
    }

    private static void closeLock(FileChannel lock) {
        if (lock != null) {
            try {
                lock.close();
            } catch (IOException failure) {
                System.err.println("Could not close the task file lock: " + failure.getMessage());
            }
        }
    }
}
