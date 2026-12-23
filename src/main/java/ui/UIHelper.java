package ui;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;

/**
 * Small helper methods shared by all JFrame Forms (not a form itself):
 * table styling, coloured status cells and message dialogs.
 */
public final class UIHelper {

    public static final Color GREEN = new Color(46, 139, 98);
    public static final Color DARK = new Color(20, 53, 42);
    public static final Color ORANGE = new Color(224, 145, 47);
    public static final Color RED = new Color(214, 69, 69);
    public static final Color LIGHT = new Color(227, 243, 234);

    private UIHelper() { }

    /** Installs the Nimbus look and feel (same as the NetBeans-generated main method). */
    public static void installLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ex) {
            // keep the default look and feel
        }
        UIManager.put("nimbusBase", new Color(46, 107, 82));
        UIManager.put("nimbusSelectionBackground", GREEN);
        UIManager.put("nimbusFocus", new Color(124, 196, 160));
    }

    /** Taller rows, bold header, single selection. */
    public static void styleTable(JTable table) {
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(false);
        JTableHeader h = table.getTableHeader();
        h.setFont(new Font("Segoe UI", Font.BOLD, 13));
        h.setReorderingAllowed(false);
    }

    /** Renderer that colours text: red for Expired/Spoiled/FAIL, orange for "Use ...", green for OK/PASS. */
    public static DefaultTableCellRenderer statusRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, f, r, c);
                String s = v == null ? "" : v.toString();
                setFont(getFont().deriveFont(Font.BOLD));
                if (s.startsWith("Expired") || s.startsWith("Spoiled") || s.equals("FAIL") || s.startsWith("not")) {
                    setForeground(RED);
                } else if (s.startsWith("Use") || s.contains("check")) {
                    setForeground(ORANGE);
                } else {
                    setForeground(GREEN);
                }
                if (sel) setForeground(Color.WHITE);   // readable on the green selection highlight
                return this;
            }
        };
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Please check your input", JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "SmartPantry", JOptionPane.INFORMATION_MESSAGE);
    }

    public static String capitalize(String s) {
        return s == null || s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Parses a positive number or returns -1 if the text is not a valid positive number. */
    public static double parsePositive(String text) {
        try {
            double d = Double.parseDouble(text.trim());
            return d > 0 && d < 100000 ? d : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
