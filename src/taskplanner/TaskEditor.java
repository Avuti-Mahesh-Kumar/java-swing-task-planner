package taskplanner;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

final class TaskEditor extends JDialog {
    private final JTextField title = new JTextField(28);
    private final JTextArea description = new JTextArea(4, 28);
    private final JComboBox<Priority> priority = new JComboBox<>(Priority.values());
    private final JTextField dueDate = new JTextField(13);
    private final JLabel error = Ui.label(" ", 13, Font.PLAIN, Ui.RED);
    private boolean saved;

    private TaskEditor(Component parent, TaskManager manager, Task original) {
        super(SwingUtilities.getWindowAncestor(parent), original == null ? "New task" : "Edit task",
                Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(Ui.WHITE);
        content.setBorder(Ui.padding(20, 24, 20, 24));
        setContentPane(content);

        JLabel heading = Ui.label(getTitle(), 24, Font.BOLD, Ui.INK);
        content.add(heading, BorderLayout.NORTH);

        title.setBorder(Ui.fieldBorder());
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setBorder(Ui.padding(8, 10, 8, 10));
        JScrollPane descriptionScroll = new JScrollPane(description);
        descriptionScroll.setBorder(BorderFactory.createLineBorder(Ui.LINE));
        dueDate.setBorder(Ui.fieldBorder());
        title.setFont(Ui.font(14, Font.PLAIN));
        description.setFont(Ui.font(14, Font.PLAIN));
        dueDate.setFont(Ui.font(14, Font.PLAIN));
        priority.setFont(Ui.font(14, Font.PLAIN));
        priority.setSelectedItem(Priority.MEDIUM);

        JPanel details = Ui.clearPanel(new BorderLayout(0, 13));
        details.add(field("Title", title, title), BorderLayout.NORTH);
        details.add(field("Description (optional)", descriptionScroll, description), BorderLayout.CENTER);
        JPanel options = Ui.clearPanel(new GridLayout(1, 2, 12, 0));
        options.add(field("Priority", priority, priority));
        options.add(field("Due date (YYYY-MM-DD, optional)", dueDate, dueDate));
        details.add(options, BorderLayout.SOUTH);
        content.add(details, BorderLayout.CENTER);

        if (original != null) {
            title.setText(original.title());
            description.setText(original.description());
            description.setCaretPosition(0);
            priority.setSelectedItem(original.priority());
            dueDate.setText(original.dueDate() == null ? "" : original.dueDate().toString());
        }

        var cancel = Ui.button("Cancel", Ui.INK, Ui.BACKGROUND, Ui.BLUE_SOFT);
        var save = Ui.button(original == null ? "Add task" : "Save changes", Ui.WHITE, Ui.BLUE, Ui.BLUE.darker());
        cancel.addActionListener(event -> dispose());
        save.addActionListener(event -> save(manager, original));
        JPanel buttons = Ui.clearPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(cancel);
        buttons.add(save);
        JPanel footer = Ui.clearPanel(new BorderLayout(0, 8));
        footer.add(error, BorderLayout.NORTH);
        footer.add(buttons, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        getRootPane().getActionMap().put("cancel", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                dispose();
            }
        });
        pack();
        setMinimumSize(new Dimension(getWidth(), getHeight()));
        setLocationRelativeTo(parent);
        SwingUtilities.invokeLater(title::requestFocusInWindow);
    }

    static boolean show(Component parent, TaskManager manager, Task original) {
        TaskEditor editor = new TaskEditor(parent, manager, original);
        editor.setVisible(true);
        return editor.saved;
    }

    private void save(TaskManager manager, Task original) {
        String name = title.getText().strip();
        if (name.isEmpty()) {
            showError("Enter a task title.", title);
            return;
        }

        String dateText = dueDate.getText().strip();
        LocalDate date;
        try {
            date = dateText.isEmpty() ? null : LocalDate.parse(dateText);
        } catch (DateTimeParseException invalidDate) {
            showError("Enter a valid date in YYYY-MM-DD format.", dueDate);
            return;
        }

        try {
            Priority selectedPriority = (Priority) priority.getSelectedItem();
            if (original == null) {
                manager.add(name, description.getText(), selectedPriority, date);
            } else {
                manager.edit(original.id(), name, description.getText(), selectedPriority, date);
            }
            saved = true;
            dispose();
        } catch (IOException saveFailure) {
            JOptionPane.showMessageDialog(this, "Could not save the task.\n" + saveFailure.getMessage(),
                    "Save failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showError(String message, JTextField field) {
        error.setText(message);
        field.requestFocusInWindow();
    }

    private static JPanel field(String text, JComponent input, Component labelledComponent) {
        JPanel field = Ui.clearPanel(new BorderLayout(0, 5));
        JLabel label = Ui.label(text, 13, Font.BOLD, Ui.INK);
        label.setLabelFor(labelledComponent);
        field.add(label, BorderLayout.NORTH);
        field.add(input, BorderLayout.CENTER);
        return field;
    }
}
