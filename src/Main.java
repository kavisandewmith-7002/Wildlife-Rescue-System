import exception.RescueException;
import service.IncidentManager;
import storage.FileManager;
import ui.ConsoleApp;
import util.AppLogger;
import util.SampleData;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Entry point: loads data (creating demo data on first run) and starts the console UI. */
public class Main {
    public static void main(String[] args) {
        Path dataDir = Paths.get("data");
        IncidentManager manager = new IncidentManager(dataDir, new FileManager());
        try {
            boolean firstRun = !Files.exists(manager.getTeamsFile());
            manager.loadData();
            if (firstRun) {
                SampleData.seed(manager);
                System.out.println("First run: demo teams and incidents created in the data/ folder.");
            }
            new ConsoleApp(manager).run();
        } catch (RescueException e) {
            System.out.println("Fatal error: " + e.getMessage());
            AppLogger.get().severe("Fatal: " + e.getMessage());
        }
    }
}
