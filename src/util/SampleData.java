package util;

import exception.RescueException;
import model.*;
import service.IncidentManager;

import java.util.List;

// Populates the system with initial demo teams and incidents on first launch
public final class SampleData {
    // Private constructor to prevent creating instances of this utility class
    private SampleData() { }

    // Helper to convert equipment name strings into a list of Equipment objects
    private static List<Equipment> eq(String... names) {
        return java.util.Arrays.stream(names).map(Equipment::new).toList();
    }

    // Registers sample rescue teams and creates starter incidents
    public static void seed(IncidentManager m) throws RescueException {
        m.registerTeam(new RescueTeam("T001", List.of("Asha", "Ben"), List.of("bird"),
                List.of("first aid", "trapped rescue", "animal care", "relocation"),
                eq("net", "cage", "ladder"), TeamStatus.AVAILABLE, 2, 0));
        m.registerTeam(new RescueTeam("T002", List.of("Chamari", "Dev", "Esha"), List.of("reptile", "mammal"),
                List.of("first aid", "animal care", "trapped rescue"),
                eq("net", "cage", "snake hook"), TeamStatus.AVAILABLE, 3, 0));
        m.registerTeam(new RescueTeam("T003", List.of("Farid", "Gayan"), List.of("bird", "mammal"),
                List.of("trapped rescue", "relocation", "first aid"),
                eq("ladder", "rope", "harness", "net"), TeamStatus.AVAILABLE, 1, 0));
        m.registerTeam(new RescueTeam("T004", List.of("Hana"), List.of("reptile"),
                List.of("first aid"), eq("cage"), TeamStatus.UNAVAILABLE, 1, 0));

        // Submit sample wildlife incidents
        m.reportIncident("Nimal", "0771234567", "bird", "Owl", "injured", "Galle Road near bus stand",
                1, true, List.of("net", "cage"));
        m.reportIncident("Kamal", "0779876543", "mammal", "Monkey", "trapped", "Construction site, Main Street",
                2, false, List.of("rope", "harness"));
        RescueIncident py = m.reportIncident("Sara", "0712223334", "reptile", "Python", "displaced",
                "Garden, Lake View Lane", 1, false, List.of("snake hook"));
        m.reportIncident("Ruwan", "0755556667", "bird", "Crow", "abandoned", "Temple Park", 3, false, List.of());
        // Complete one incident so reports have sample completed data
        m.assignTeam(py.getIncidentId(), "T002");
        m.updateStatus(py.getIncidentId(), IncidentStatus.COMPLETED);
    }
}
