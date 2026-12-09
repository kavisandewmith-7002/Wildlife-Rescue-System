package ui;

import exception.RescueException;
import model.*;
import service.ConcurrencyDemo;
import service.IncidentManager;
import util.AppLogger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import java.util.logging.Logger;

// Command-line user interface for reporters, coordinators, and rescue teams
public class ConsoleApp {
    private static final Logger LOG = AppLogger.get();
    private final IncidentManager manager;
    private final Scanner in = new Scanner(System.in);

    // Connects the UI to the main IncidentManager
    public ConsoleApp(IncidentManager manager) {
        this.manager = manager;
    }

    // Main loop where users select their role before entering a specific menu
    public void run() {
        System.out.println(" ");
        System.out.println("====== Urban Wildlife Rescue Coordination System ======");
        try {
            boolean running = true;
            while (running) {
                System.out.println("\n===== Choose your role =====");
                System.out.println("1) Reporter (member of the public)");
                System.out.println("2) Rescue Coordinator");
                System.out.println("3) Rescue Team member");
                System.out.println("0) Exit");
                String role = readLine("\nChoose your role: ").trim();
                try {
                    switch (role) {
                        case "1": reporterMenu(); break;
                        case "2": coordinatorMenu(); break;
                        case "3": teamMenu(); break;
                        case "0": running = false; break;
                        default: System.out.println("Invalid option, please enter 0-3.");
                    }
                } catch (RescueException e) {
                    System.out.println("ERROR: " + e.getMessage());
                    LOG.warning("Login failed: " + e.getMessage());
                }
            }
        } catch (IllegalStateException e) {
            System.out.println("\nInput closed.");
        }
        System.out.println("Goodbye!");
    }

    // --- Reporter Menu ---

    // Logs in a reporter and displays actions to report or view their own incidents
    private void reporterMenu() throws RescueException {
        String name = readLine("Enter your name: ");
        String contact = readLine("Enter your contact number: ");
        Reporter me = new Reporter(name, contact);          // validates the details
        System.out.println("Logged in as " + me);
        LOG.info("Login: " + me);
        while (true) {
            System.out.println("\n=== Reporter menu ===");
            System.out.println("1) Report a new incident   \n2) View one of my incidents   \n3) List my incidents   \n0) Log out");
            String c = readLine("\nChoose an option: ").trim();
            try {
                switch (c) {
                    case "1": reportIncident(me); break;
                    case "2": viewMyIncident(me); break;
                    case "3": listIncidents(myIncidents(me)); break;
                    case "0": return;
                    default: System.out.println("Invalid option, please enter 0-3.");
                }
            } catch (RescueException e) {
                System.out.println("ERROR: " + e.getMessage());
                LOG.warning("Reporter action failed: " + e.getMessage());
            }
        }
    }

    // Filters all incidents to find only those submitted by the logged-in reporter
    private List<RescueIncident> myIncidents(Reporter me) {
        List<RescueIncident> mine = new ArrayList<>();
        for (RescueIncident i : manager.getAllIncidents()) {
            if (i.getReporter().getName().equalsIgnoreCase(me.getName())
                    && i.getReporter().getContactDetails().equals(me.getContactDetails())) mine.add(i);
        }
        return mine;
    }

    // Displays details for an incident after verifying it belongs to the reporter
    private void viewMyIncident(Reporter me) throws RescueException {
        RescueIncident i = manager.findIncident(readLine("Incident ID: "));
        boolean mine = myIncidents(me).contains(i);
        if (!mine) throw new exception.InvalidIncidentException("That incident was not reported by you");
        System.out.println(i.toDetailString());
    }

    // --- Coordinator Menu ---

    // Logs in a coordinator and shows full system management options
    private void coordinatorMenu() throws RescueException {
        String name = readLine("Enter your name: ");
        String contact = readLine("Enter your contact number: ");
        RescueCoordinator me = new RescueCoordinator(name, contact, "C001");
        System.out.println("Logged in as " + me);
        LOG.info("Login: " + me);
        while (true) {
            System.out.println("\n=== Coordinator menu ===");
            System.out.println("1) View incident        \n2) List incidents       \n3) Register team");
            System.out.println("4) List teams           \n5) Search teams         \n6) Assign team");
            System.out.println("7) Update status        \n8) Generate report      \n9) Concurrency demo");
            System.out.println("0) Log out");
            String c = readLine("Choose an option: ").trim();
            try {
                switch (c) {
                    case "1": viewIncident(); break;
                    case "2": listIncidents(manager.getAllIncidents()); break;
                    case "3": registerTeam(); break;
                    case "4": listTeams(); break;
                    case "5": searchTeams(); break;
                    case "6": assignTeam(); break;
                    case "7": updateStatus(null); break;
                    case "8": System.out.println(manager.generateReport()); System.out.println("(also saved to data/rescue_report.txt)"); break;
                    case "9": new ConcurrencyDemo(manager).run(); break;
                    case "0": return;
                    default: System.out.println("Invalid option, please enter 0-9.");
                }
            } catch (RescueException e) {
                System.out.println("ERROR: " + e.getMessage());
                LOG.warning("Coordinator action failed: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    // --- Rescue Team Menu ---

    // Logs in a rescue team by ID and shows their assigned incidents
    private void teamMenu() throws RescueException {
        RescueTeam team = manager.findTeam(readLine("Your team ID: "));
        System.out.println("Logged in as team " + team.getTeamId() + " " + team.getMembers());
        LOG.info("Login: team " + team.getTeamId());
        while (true) {
            System.out.println("\n=== Rescue team menu (" + team.getTeamId() + ") ===");
            System.out.println("1) My assigned incidents   \n2) View incident   \n3) Update incident status   \n0) Log out");
            String c = readLine("Choose an option: ").trim();
            try {
                switch (c) {
                    case "1": listIncidents(teamIncidents(team)); break;
                    case "2": viewIncident(); break;
                    case "3": updateStatus(team); break;
                    case "0": return;
                    default: System.out.println("Invalid option, please enter 0-3.");
                }
            } catch (RescueException e) {
                System.out.println("ERROR: " + e.getMessage());
                LOG.warning("Team action failed: " + e.getMessage());
            }
        }
    }

    // Filters all incidents to find only those assigned to the given team
    private List<RescueIncident> teamIncidents(RescueTeam team) {
        List<RescueIncident> list = new ArrayList<>();
        for (RescueIncident i : manager.getAllIncidents())
            if (i.getAssignedTeam() != null && i.getAssignedTeam().getTeamId().equals(team.getTeamId())) list.add(i);
        return list;
    }

    // --- Menu Actions ---

    // Prompts the reporter for incident details and submits a new incident
    private void reportIncident(Reporter me) throws RescueException {
        String name = me.getName();
        String contact = me.getContactDetails();
        String category = readLine("Animal type (bird/reptile/mammal): ");
        String species = readLine("Species (e.g. owl): ");
        String condition = readLine("Condition (injured/trapped/abandoned/displaced): ");
        String location = readLine("Location: ");
        int count = readInt("Number of animals: ");
        boolean danger = readYesNo("Immediate danger? (y/n): ");
        String eq = readLine("Special equipment needed (comma separated, blank for none): ");
        RescueIncident i = manager.reportIncident(name, contact, category, species, condition, location,
                count, danger, splitComma(eq));
        System.out.println("Incident created!\n" + i.toDetailString());
        if (manager.searchAvailableTeams(i.getIncidentId()).isEmpty())
            System.out.println("No suitable team available now -> status stays PENDING_ASSIGNMENT.");
    }

    // Prompts for an incident ID and prints its full details
    private void viewIncident() throws RescueException {
        System.out.println(manager.findIncident(readLine("Incident ID: ")).toDetailString());
    }

    // Prints a formatted table of the provided incidents
    private void listIncidents(List<RescueIncident> all) {
        if (all.isEmpty()) { System.out.println("No incidents yet."); return; }
        System.out.printf("%-9s %-8s %3s  %-18s %-14s %s%n", "ID", "LEVEL", "PTS", "STATUS", "SPECIES", "LOCATION");
        for (RescueIncident i : all) System.out.println(i);
    }

    // Prompts for team details and registers a new rescue team
    private void registerTeam() throws RescueException {
        String id = readLine("Team ID: ");
        List<String> members = splitComma(readLine("Members (comma separated): "));
        List<String> cats = splitComma(readLine("Animal categories (bird,reptile,mammal): "));
        List<String> skills = splitComma(readLine("Skills (e.g. first aid, trapped rescue, animal care, relocation): "));
        List<Equipment> eq = new ArrayList<>();
        for (String s : splitComma(readLine("Equipment (comma separated): "))) eq.add(new Equipment(s));
        TeamStatus status = TeamStatus.fromString(readLine("Status (available/assigned/unavailable): "));
        int max = readInt("Max simultaneous incidents: ");
        manager.registerTeam(new RescueTeam(id, members, cats, skills, eq, status, max, 0));
        System.out.println("Team registered.");
    }

    // Prints all registered rescue teams
    private void listTeams() {
        List<RescueTeam> all = manager.getAllTeams();
        if (all.isEmpty()) System.out.println("No teams yet.");
        for (RescueTeam t : all) System.out.println(t);
    }

    // Finds and displays suitable teams for a specific incident
    private void searchTeams() throws RescueException {
        String id = readLine("Incident ID: ");
        List<RescueTeam> found = manager.searchAvailableTeams(id);
        if (found.isEmpty()) System.out.println("No suitable available team. Incident stays PENDING_ASSIGNMENT.");
        else { System.out.println("Suitable teams (best first):"); for (RescueTeam t : found) System.out.println("  " + t); }
    }

    // Suggests the best-matching team and assigns a chosen team to an incident
    private void assignTeam() throws RescueException {
        String incidentId = readLine("Incident ID: ");
        List<RescueTeam> found = manager.searchAvailableTeams(incidentId);
        System.out.println(found.isEmpty() ? "(no suitable teams found by the matcher)" : "Suggested: " + found.get(0).getTeamId());
        manager.assignTeam(incidentId, readLine("Team ID to assign: "));
        System.out.println("Team assigned.");
    }

    // Updates an incident's status; restricts team members to only their own assigned incidents
    private void updateStatus(RescueTeam team) throws RescueException {
        String id = readLine("Incident ID: ");
        if (team != null) {
            RescueIncident inc = manager.findIncident(id);
            if (inc.getAssignedTeam() == null || !inc.getAssignedTeam().getTeamId().equals(team.getTeamId()))
                throw new exception.InvalidIncidentException("That incident is not assigned to your team");
        }
        IncidentStatus s = IncidentStatus.fromString(readLine("New status (in_progress/completed): "));
        manager.updateStatus(id, s);
        System.out.println("Status updated.");
    }

    // --- Input Helpers ---

    // Prints a prompt and reads a line of user input
    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) throw new IllegalStateException("no more input");
        return in.nextLine();
    }

    // Keeps prompting until the user enters a valid whole number
    private int readInt(String prompt) {
        while (true) {
            String s = readLine(prompt).trim();
            try { return Integer.parseInt(s); }
            catch (NumberFormatException e) { System.out.println("Please enter a whole number."); }
        }
    }

    // Keeps prompting until the user enters yes (y) or no (n)
    private boolean readYesNo(String prompt) {
        while (true) {
            String s = readLine(prompt).trim().toLowerCase();
            if (s.equals("y") || s.equals("yes")) return true;
            if (s.equals("n") || s.equals("no")) return false;
            System.out.println("Please answer y or n.");
        }
    }

    // Splits a comma-separated string into a list of trimmed, non-empty items
    private static List<String> splitComma(String text) {
        List<String> out = new ArrayList<>();
        for (String p : text.split(",")) if (!p.isBlank()) out.add(p.trim());
        return out;
    }
}
