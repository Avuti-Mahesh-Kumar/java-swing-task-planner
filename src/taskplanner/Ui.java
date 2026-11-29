package taskplanner;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

final class Ui {
    static final Color BACKGROUND = new Color(0xF3F5FA);
    static final Color INK = new Color(0x18223A);
    static final Color MUTED = new Color(0x52617A);
    static final Color LINE = new Color(0xDDE3EF);
    static final Color BLUE = new Color(0x414DD2);
    static final Color BLUE_SOFT = new Color(0xEAEDFF);
    static final Color GREEN = new Color(0x20684C);
    static final Color GREEN_SOFT = new Color(0xE4F5EB);
    static final Color AMBER = new Color(0x86570D);
    static final Color AMBER_SOFT = new Color(0xFFF1D8);
    static final Color RED = new Color(0xA42D46);
    static final Color RED_SOFT = new Color(0xFCE8ED);
    static final Color WHITE = Color.WHITE;

    private Ui() { }

    static Font font(int size, int style) {
        return UIManager.getFont("Label.font").deriveFont(style, (float) size);
    }

    static JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.putClientProperty("html.disable", true);
        label.setFont(font(size, style));
        label.setForeground(color);
        return label;
    }

    static JPanel clearPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static JPanel card(LayoutManager layout, Color color) {
        return new JPanel(layout) {
            {
                setOpaque(false);
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                roundedFill(this, graphics, color, 19);
                super.paintComponent(graphics);
            }
        };
    }

    static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    static Border fieldBorder() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE), padding(7, 10, 7, 10));
    }

    static JButton button(String text, Color foreground, Color background, Color hover) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Color fill = getModel().isRollover() || getModel().isArmed() ? hover : background;
                roundedFill(this, graphics, isEnabled() ? fill : BACKGROUND, 11);
                super.paintComponent(graphics);
                if (isFocusOwner() || (isDefaultButton() && isEnabled())) {
                    Graphics copy = graphics.create();
                    copy.setColor(isFocusOwner() ? INK : BLUE);
                    copy.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 11, 11);
                    copy.dispose();
                }
            }
        };
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(padding(9, 14, 9, 14));
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFont(font(13, Font.BOLD));
        button.setForeground(foreground);
        return button;
    }

    static void roundedFill(JComponent component, Graphics graphics, Color color, int radius) {
        roundedFill(graphics, color, 0, 0, component.getWidth(), component.getHeight(), radius);
    }

    static void roundedFill(Graphics graphics, Color color, int x, int y, int width, int height, int radius) {
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        copy.setColor(color);
        copy.fillRoundRect(x, y, width, height, radius, radius);
        copy.dispose();
    }
}
