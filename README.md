# Task Planner

Task Planner is an offline Java desktop application for a second-year B.Tech CSE project. The Swing dashboard lets you add, edit, complete, reopen, and delete tasks. Each task has a unique ID, a title, a priority, and an optional description and deadline.

## Run in Visual Studio Code

Install JDK 17 or later, open this folder in VS Code, and run these commands in its integrated terminal. The same commands work from a terminal opened in the project root.

```sh
javac --release 17 -d out -sourcepath src src/taskplanner/Main.java
java -cp out taskplanner.Main
```

With Java support installed in VS Code, you can also open `Main.java` and use **Run Java**. The app uses only the JDK and works offline.

## Use the app

1. Click **New task**, enter a title and choose High, Medium, or Low priority. Enter a deadline in `YYYY-MM-DD` format or leave it blank.
2. Use **Search** to match a title, description, or ID such as `#3`. Use the status menu to show all, pending, completed, or overdue tasks. Pending includes overdue tasks.
3. Click a column header to sort the task table. Select a row to edit, complete, reopen, or delete the task. Double-click a row or press Enter while it is selected to edit it.
4. Review **Up next** for the first four pending tasks. High priority comes first. Within each priority, earlier deadlines come first, then tasks without deadlines. Tasks tied on priority and deadline are ordered by ID. A pending task becomes overdue the day after its deadline.

## How the collections work

| Collection | Role | Example |
| --- | --- | --- |
| `ArrayList<Task>` | Holds the master task list in insertion order | Search and status filters walk the list once. |
| `HashMap<Integer, Task>` | Indexes tasks by their unique ID | Edit, complete, reopen, and delete use direct lookup. |
| `PriorityQueue<Task>` | Orders pending tasks for the schedule | **Up next** takes tasks from a copy of the queue in priority order. |

`TaskManager` owns all three collections. It saves the proposed task list before updating the in-memory state. After a successful save, it rebuilds the lookup and schedule from the master list. An immutable `Task` record represents a task, and the `Priority` enum defines its allowed priority levels.

## Data and project structure

The app saves every successful change to a UTF-8 file at `.task-planner/tasks.properties` in your home folder. Closing the app and starting it again restores tasks and their IDs. Keep a copy of that file to back up your tasks. For a separate demo list, pass a path on the command line.

```sh
java -cp out taskplanner.Main out/demo-tasks.properties
```

- `Main` starts the Swing window and manages the file lock.
- `TaskDashboard` displays tasks and the schedule. `TaskEditor` handles the add and edit form. `Ui` contains shared styling.
- `TaskManager` handles task operations, and `TaskFile` reads and writes the local data file.

## Classroom demo

Add a low-priority task with an early deadline, a high-priority task with a later deadline, and a high-priority task due yesterday. Point out how the two high-priority tasks lead **Up next** and how the dashboard flags the overdue task. Complete the overdue task, search for it by ID, and switch to the Completed filter. Restart the app to demonstrate that the tasks and their completion status were saved.

To track the source with Git, run `git init`, `git add .`, and `git commit -m "Build Java Swing task planner"` in the project root. Create a GitHub repository and use its remote setup commands when you are ready to share the project. Build output and the demo data created by the command above are ignored by Git.
