package taskplanner;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class TaskDashboard extends JPanel {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.ENGLISH);
    private static final DateTimeFormatter TODAY = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH);
    private static final Color HEADER = new Color(0x202949);
    private static final Color HEADER_TEXT = new Color(0xD9E0F8);
    private static final int UPCOMING_LIMIT = 4;

    private final TaskManager manager;
    private LocalDate today = LocalDate.now();
    private final JLabel currentDate = Ui.label("", 14, Font.PLAIN, HEADER_TEXT);
    private final JLabel total = countLabel(Ui.INK);
    private final JLabel pending = countLabel(Ui.BLUE);
    private final JLabel completed = countLabel(Ui.GREEN);
    private final JLabel overdue = countLabel(Ui.RED);
    private final JTextField search = new JTextField(15);
    private final JComboBox<TaskManager.Filter> filter = new JComboBox<>(TaskManager.Filter.values());
    private final TaskTableModel model = new TaskTableModel();
    private final JTable table = new JTable(model);
    private final CardLayout tableLayout = new CardLayout();
    private final JPanel tableCards = Ui.clearPanel(tableLayout);
    private final JLabel emptyMessage = Ui.label("", 16, Font.BOLD, Ui.MUTED);
    private final JLabel rowCount = Ui.label("", 12, Font.PLAIN, Ui.MUTED);
    private final JPanel schedule = Ui.clearPanel(new GridLayout(0, 1, 0, 9));
    private final JButton edit = Ui.button("Edit", Ui.INK, Ui.BACKGROUND, Ui.BLUE_SOFT);
    private final JButton toggle = Ui.button("Complete", Ui.BLUE, Ui.BLUE_SOFT, new Color(0xDBE0FF));
    private final JButton delete = Ui.button("Delete", Ui.RED, Ui.RED_SOFT, new Color(0xF8D6DF));

    TaskDashboard(TaskManager manager) {
        super(new BorderLayout(0, 15));
        this.manager = manager;
        setBackground(Ui.BACKGROUND);
        setBorder(Ui.padding(20, 22, 20, 22));
        setPreferredSize(new Dimension(1120, 720));

        JPanel top = Ui.clearPanel(new BorderLayout(0, 15));
        top.add(buildHeader(), BorderLayout.NORTH);
        top.add(buildSummary(), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel workspace = Ui.clearPanel(new BorderLayout(15, 0));
        workspace.add(buildTaskList(), BorderLayout.CENTER);
        workspace.add(buildSchedule(), BorderLayout.EAST);
        add(workspace, BorderLayout.CENTER);
        refreshDashboard();
    }

    void refreshDate() {
        if (!today.equals(LocalDate.now())) {
            refreshDashboard();
        }
    }

    private JPanel buildHeader() {
        JPanel header = Ui.card(new BorderLayout(15, 0), HEADER);
        header.setBorder(Ui.padding(19, 22, 19, 22));
        JPanel brand = Ui.clearPanel(new BorderLayout(13, 0));
        JLabel mark = Ui.label("\u2713", 23, Font.BOLD, Ui.WHITE);
        mark.setHorizontalAlignment(JLabel.CENTER);
        JPanel icon = Ui.card(new BorderLayout(), Ui.BLUE);
        icon.setPreferredSize(new Dimension(43, 43));
        icon.add(mark);
        brand.add(icon, BorderLayout.WEST);
        brand.add(Ui.label("Task Planner", 30, Font.BOLD, Ui.WHITE), BorderLayout.CENTER);
        header.add(brand, BorderLayout.WEST);

        var newTask = Ui.button("+ New task", Ui.WHITE, Ui.BLUE, new Color(0x5661E8));
        newTask.addActionListener(event -> openEditor(null));
        JPanel actions = Ui.clearPanel(new GridBagLayout());
        actions.add(currentDate);
        actions.add(Box.createHorizontalStrut(17));
        actions.add(newTask);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSummary() {
        JPanel summary = Ui.clearPanel(new GridLayout(1, 4, 12, 0));
        summary.add(summaryCard("Total tasks", total, Ui.LINE));
        summary.add(summaryCard("Pending", pending, Ui.BLUE));
        summary.add(summaryCard("Completed", completed, Ui.GREEN));
        summary.add(summaryCard("Overdue", overdue, Ui.RED));
        return summary;
    }

    private JPanel buildTaskList() {
        JPanel tasks = Ui.card(new BorderLayout(0, 14), Ui.WHITE);
        tasks.setBorder(Ui.padding(16, 17, 15, 17));
        JPanel tools = Ui.clearPanel(new BorderLayout(10, 0));
        tools.add(Ui.label("Tasks", 21, Font.BOLD, Ui.INK), BorderLayout.WEST);
        JPanel filters = Ui.clearPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JLabel searchLabel = Ui.label("Search", 13, Font.PLAIN, Ui.MUTED);
        searchLabel.setLabelFor(search);
        search.setToolTipText("Search by title, description or task ID");
        search.setFont(Ui.font(13, Font.PLAIN));
        search.setBorder(Ui.fieldBorder());
        filter.setFont(Ui.font(13, Font.PLAIN));
        filter.getAccessibleContext().setAccessibleName("Task status filter");
        filters.add(searchLabel);
        filters.add(search);
        filters.add(filter);
        tools.add(filters, BorderLayout.CENTER);
        tasks.add(tools, BorderLayout.NORTH);

        configureTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.getViewport().setBackground(Ui.WHITE);
        scroll.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        JPanel empty = Ui.clearPanel(new GridBagLayout());
        empty.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        empty.add(emptyMessage);
        tableCards.add(scroll, "list");
        tableCards.add(empty, "empty");
        tasks.add(tableCards, BorderLayout.CENTER);

        JPanel footer = Ui.clearPanel(new BorderLayout());
        footer.add(rowCount, BorderLayout.WEST);
        JPanel buttons = Ui.clearPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        buttons.add(edit);
        buttons.add(toggle);
        buttons.add(delete);
        footer.add(buttons, BorderLayout.EAST);
        tasks.add(footer, BorderLayout.SOUTH);

        edit.addActionListener(event -> editSelected());
        toggle.addActionListener(event -> toggleSelected());
        delete.addActionListener(event -> deleteSelected());
        filter.addActionListener(event -> refreshRows());
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { refreshRows(); }
            @Override public void removeUpdate(DocumentEvent event) { refreshRows(); }
            @Override public void changedUpdate(DocumentEvent event) { refreshRows(); }
        });
        return tasks;
    }

    private void configureTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(43);
        table.setFont(Ui.font(14, Font.PLAIN));
        table.setForeground(Ui.INK);
        table.setSelectionBackground(Ui.BLUE_SOFT);
        table.setSelectionForeground(Ui.INK);
        table.setGridColor(Ui.LINE);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(Ui.BACKGROUND);
        table.getTableHeader().setForeground(Ui.MUTED);
        table.getTableHeader().setFont(Ui.font(12, Font.BOLD));
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getAccessibleContext().setAccessibleName("Tasks");

        TableRowSorter<TaskTableModel> sorter = new TableRowSorter<>(model);
        sorter.setComparator(2, Comparator.<Priority>naturalOrder());
        table.setRowSorter(sorter);
        int[] preferredWidths = {55, 290, 105, 122, 110};
        int[] minimumWidths = {45, 100, 76, 105, 94};
        TextCellRenderer text = new TextCellRenderer();
        BadgeCellRenderer badge = new BadgeCellRenderer();
        for (int index = 0; index < preferredWidths.length; index++) {
            var column = table.getColumnModel().getColumn(index);
            column.setMinWidth(minimumWidths[index]);
            column.setPreferredWidth(preferredWidths[index]);
            column.setCellRenderer(index == 2 || index == 4 ? badge : text);
        }
        table.getColumnModel().getColumn(0).setMaxWidth(80);
        table.getSelectionModel().addListSelectionListener(event -> updateSelectionActions());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && table.rowAtPoint(event.getPoint()) >= 0) {
                    editSelected();
                }
            }
        });
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "editTask");
        table.getActionMap().put("editTask", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                editSelected();
            }
        });
    }

    private JPanel buildSchedule() {
        JPanel sidebar = Ui.card(new BorderLayout(0, 16), Ui.WHITE);
        sidebar.setBorder(Ui.padding(16, 16, 16, 16));
        sidebar.setPreferredSize(new Dimension(264, 0));
        JPanel title = Ui.clearPanel(new BorderLayout(0, 5));
        title.add(Ui.label("Up next", 21, Font.BOLD, Ui.INK), BorderLayout.NORTH);
        title.add(Ui.label("By priority, then earliest deadline", 12, Font.PLAIN, Ui.MUTED), BorderLayout.SOUTH);
        sidebar.add(title, BorderLayout.NORTH);
        JPanel body = Ui.clearPanel(new BorderLayout());
        body.add(schedule, BorderLayout.NORTH);
        sidebar.add(body, BorderLayout.CENTER);
        return sidebar;
    }

    private void refreshDashboard() {
        today = LocalDate.now();
        currentDate.setText(today.format(TODAY));
        total.setText(Integer.toString(manager.totalCount()));
        pending.setText(Integer.toString(manager.pendingCount()));
        completed.setText(Integer.toString(manager.totalCount() - manager.pendingCount()));
        overdue.setText(Integer.toString(manager.overdueCount(today)));
        refreshRows();

        schedule.removeAll();
        List<Task> upcoming = manager.upcoming(UPCOMING_LIMIT);
        if (upcoming.isEmpty()) {
            schedule.add(Ui.label("No pending tasks", 14, Font.PLAIN, Ui.MUTED));
        }
        for (Task task : upcoming) {
            schedule.add(scheduleItem(task));
        }
        schedule.revalidate();
        schedule.repaint();
    }

    private void refreshRows() {
        Task selected = selectedTask();
        var activeFilter = (TaskManager.Filter) filter.getSelectedItem();
        List<Task> rows = manager.search(search.getText(), activeFilter, today);
        model.setRows(rows, today);
        tableLayout.show(tableCards, rows.isEmpty() ? "empty" : "list");
        String message = manager.totalCount() == 0 ? "Add your first task to get started." : "No matching tasks.";
        emptyMessage.setText(message);
        rowCount.setText("Showing " + rows.size() + " of " + manager.totalCount());
        if (selected != null) {
            for (int index = 0; index < rows.size(); index++) {
                if (rows.get(index).id() == selected.id()) {
                    int viewRow = table.convertRowIndexToView(index);
                    table.setRowSelectionInterval(viewRow, viewRow);
                    break;
                }
            }
        }
        updateSelectionActions();
    }

    private JPanel scheduleItem(Task task) {
        JPanel item = Ui.card(new BorderLayout(0, 5), Ui.BACKGROUND);
        item.setBorder(Ui.padding(7, 9, 7, 9));
        JLabel title = Ui.label(task.title(), 14, Font.BOLD, Ui.INK);
        item.add(title, BorderLayout.NORTH);
        JPanel details = Ui.clearPanel(new BorderLayout(6, 0));
        boolean late = task.isOverdue(today);
        String deadline = task.dueDate() == null ? "No due date" : task.dueDate().format(DATE);
        if (late) {
            deadline = "Overdue \u00b7 " + deadline;
        }
        details.add(Ui.label(deadline, 11, Font.PLAIN, late ? Ui.RED : Ui.MUTED), BorderLayout.CENTER);
        Badge priorityBadge = new Badge();
        priorityBadge.setValue(task.priority());
        details.add(priorityBadge, BorderLayout.EAST);
        item.add(details, BorderLayout.CENTER);
        return item;
    }

    private Task selectedTask() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return model.rows.get(table.convertRowIndexToModel(viewRow));
    }

    private void updateSelectionActions() {
        Task selected = selectedTask();
        edit.setEnabled(selected != null);
        toggle.setEnabled(selected != null);
        delete.setEnabled(selected != null);
        toggle.setText(selected != null && selected.completed() ? "Reopen" : "Complete");
    }

    private void editSelected() {
        Task selected = selectedTask();
        if (selected != null) {
            openEditor(selected);
        }
    }

    private void openEditor(Task original) {
        if (TaskEditor.show(this, manager, original)) {
            refreshDashboard();
        }
    }

    private void toggleSelected() {
        Task selected = selectedTask();
        if (selected == null) {
            return;
        }
        try {
            manager.setCompleted(selected.id(), !selected.completed());
            refreshDashboard();
        } catch (IOException failure) {
            showSaveFailure(failure);
        }
    }

    private void deleteSelected() {
        Task selected = selectedTask();
        if (selected == null) {
            return;
        }
        String message = "Delete task #" + selected.id() + "?";
        int answer = JOptionPane.showConfirmDialog(this, message, "Delete task",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            try {
                manager.delete(selected.id());
                refreshDashboard();
            } catch (IOException failure) {
                showSaveFailure(failure);
            }
        }
    }

    private void showSaveFailure(IOException failure) {
        JOptionPane.showMessageDialog(this, "Could not save the change.\n" + failure.getMessage(),
                "Save failed", JOptionPane.ERROR_MESSAGE);
    }

    private static JLabel countLabel(Color color) {
        return Ui.label("0", 29, Font.BOLD, color);
    }

    private static JPanel summaryCard(String title, JLabel count, Color accent) {
        JPanel card = Ui.card(new BorderLayout(0, 3), Ui.WHITE);
        card.setBorder(Ui.padding(10, 15, 10, 15));
        JPanel heading = Ui.clearPanel(new BorderLayout(8, 0));
        JLabel dot = Ui.label("\u25cf", 13, Font.PLAIN, accent);
        heading.add(dot, BorderLayout.WEST);
        heading.add(Ui.label(title, 13, Font.BOLD, Ui.MUTED), BorderLayout.CENTER);
        card.add(heading, BorderLayout.NORTH);
        card.add(count, BorderLayout.CENTER);
        return card;
    }

    private static final class TaskTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Task", "Priority", "Due date", "Status"};
        private final Class<?>[] types = {Integer.class, String.class, Priority.class, LocalDate.class, String.class};
        private List<Task> rows = List.of();
        private LocalDate today;

        void setRows(List<Task> rows, LocalDate today) {
            this.rows = rows;
            this.today = today;
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }
        @Override public Class<?> getColumnClass(int column) { return types[column]; }

        @Override
        public Object getValueAt(int row, int column) {
            Task task = rows.get(row);
            return switch (column) {
                case 0 -> task.id();
                case 1 -> task.title();
                case 2 -> task.priority();
                case 3 -> task.dueDate();
                case 4 -> task.completed() ? "Completed" : task.isOverdue(today) ? "Overdue" : "Pending";
                default -> throw new IndexOutOfBoundsException(column);
            };
        }
    }

    private static final class TextCellRenderer extends DefaultTableCellRenderer {
        TextCellRenderer() {
            putClientProperty("html.disable", true);
            setBorder(Ui.padding(0, 10, 0, 5));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setBorder(Ui.padding(0, 10, 0, 5));
            setForeground(column == 1 ? Ui.INK : Ui.MUTED);
            setFont(Ui.font(13, column == 1 ? Font.BOLD : Font.PLAIN));
            setText(value instanceof LocalDate date ? date.format(DATE)
                    : value == null ? "\u2014" : value.toString());
            return this;
        }
    }

    private static final class BadgeCellRenderer extends Badge implements TableCellRenderer {
        BadgeCellRenderer() {
            setBorder(Ui.padding(0, 16, 0, 4));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            setValue(value);
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            graphics.setColor(getBackground());
            graphics.fillRect(0, 0, getWidth(), getHeight());
            super.paintComponent(graphics);
        }
    }

    private static class Badge extends JLabel {
        private Color fill = Ui.BLUE_SOFT;

        Badge() {
            setFont(Ui.font(11, Font.BOLD));
            setBorder(Ui.padding(3, 8, 3, 8));
        }

        void setValue(Object value) {
            setText(value.toString());
            switch (value.toString()) {
                case "High", "Overdue" -> setColors(Ui.RED, Ui.RED_SOFT);
                case "Medium" -> setColors(Ui.AMBER, Ui.AMBER_SOFT);
                case "Low", "Completed" -> setColors(Ui.GREEN, Ui.GREEN_SOFT);
                default -> setColors(Ui.BLUE, Ui.BLUE_SOFT);
            }
        }

        private void setColors(Color foreground, Color background) {
            setForeground(foreground);
            fill = background;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            FontMetrics metrics = getFontMetrics(getFont());
            int x = getInsets().left - 8;
            int width = Math.min(getWidth() - x, metrics.stringWidth(getText()) + 16);
            int height = metrics.getHeight() + 6;
            Ui.roundedFill(graphics, fill, x, (getHeight() - height) / 2, width, height, 12);
            super.paintComponent(graphics);
        }
    }
}
