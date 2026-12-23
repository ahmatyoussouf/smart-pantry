package app;

import data.DataRepository;
import service.AppState;
import ui.UIHelper;
import ui.WindowManager;

import javax.swing.*;

/**
 * SmartPantry - AI-Driven Smart Pantry and Meal Planning Advisor
 *
 * Entry point: loads the local CSV data and opens the Main Menu window (a JFrame Form).
 */
public class Main {

    public static void main(String[] args) {
        UIHelper.installLookAndFeel();
        java.awt.EventQueue.invokeLater(() -> {
            try {
                AppState app = new AppState(new DataRepository());
                WindowManager.start(app);
                if (!app.getRepository().getWarnings().isEmpty()) {
                    JOptionPane.showMessageDialog(null, "Some data rows could not be loaded:\n"
                            + String.join("\n", app.getRepository().getWarnings()), "Data warning", JOptionPane.WARNING_MESSAGE);
                }
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, "SmartPantry could not start:\n" + e.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
