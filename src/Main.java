import database.DatabaseConnection;
import gui.PortalApp;
import javafx.application.Application;

public class Main {
    public static void main(String[] args) {
        try {
            DatabaseConnection.initialize();
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }
        Application.launch(PortalApp.class, args);
    }
}
