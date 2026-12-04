package service;

import exception.*;
import model.*;
import storage.FileManager;
import util.AppLogger;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

// Main controller for the rescue system; uses synchronization for thread safety
public class IncidentManager {
    private static final Logger LOG = AppLogger.get();

    private final Map<String, RescueIncident> incidents = new LinkedHashMap<>();
    private final Map<String, RescueTeam> teams = new LinkedHashMap<>();
    private final PriorityCalculator calculator = new PriorityCalculator();
    private final TeamMatcher matcher = new TeamMatcher();
    private final FileManager fileManager;
    private final Path incidentsFile;
    private final Path teamsFile;
    private final Path reportFile;
    private final AtomicInteger idCounter = new AtomicInteger(0);

    // Sets up file paths for saving and loading data
    public IncidentManager(Path dataDir, FileManager fileManager) {
        this.fileManager = fileManager;
        this.incidentsFile = dataDir.resolve("incidents.csv");
        this.teamsFile = dataDir.resolve("teams.csv");
        this.reportFile = dataDir.resolve("rescue_report.txt");
    }

    public Path getTeamsFile() { return teamsFile; }

    // --- Loading & Saving ---
    // Loads teams first, then incidents, and updates the ID counter
    public synchronized void loadData() throws DataFileException {
        teams.clear();
        incidents.clear();
        for (RescueTeam t : fileManager.loadTeams(teamsFile)) teams.put(t.getTeamId(), t);
        for (RescueIncident i : fileManager.loadIncidents(incidentsFile, teams.values())) {
            incidents.put(i.getIncidentId(), i);
            idCounter.accumulateAndGet(numberPart(i.getIncidentId()), Math::max);
        }
        LOG.info("Data loaded: " + teams.size() + " teams, " + incidents.size() + " incidents");
    }

    private static int numberPart(String id) {
        if (id.startsWith("INC-")) {
            try { return Integer.parseInt(id.substring(4)); } catch (NumberFormatException ignored) { }
        }
        return 0;
    }

    // Saves current teams and incidents to CSV files
    public synchronized void saveData() throws DataFileException {
        fileManager.saveTeams(teamsFile, teams.values());
        fileManager.saveIncidents(incidentsFile, incidents.values());
    }

    // --- Incident Management ---
    // Validates inputs, creates an incident, calculates its priority, and saves it
    public RescueIncident reportIncident(String reporterName, String contact, String animalCategory,
                                         String species, String condition, String location, int animalCount,
                                         boolean immediateDanger, List<String> equipmentNames)
            throws RescueException {
        Reporter reporter = new Reporter(reporterName, contact);
        Animal animal = Animal.create(animalCategory, species, Condition.fromString(condition));
        List<Equipment> equipment = new ArrayList<>();
        if (equipmentNames != null) for (String n : equipmentNames) if (!n.isBlank()) equipment.add(new Equipment(n));
        String id = String.format("INC-%04d", idCounter.incrementAndGet());
        RescueIncident incident = new RescueIncident(id, reporter, animal, location, animalCount,
                immediateDanger, equipment);
        calculator.assess(incident);
        addIncident(incident);
        LOG.info("Incident " + id + " reported: priority " + incident.getPriorityScore()
                + " (" + incident.getPriorityLevel() + ") by thread " + Thread.currentThread().getName());
        return incident;
    }

    // Adds a new incident to memory and saves to file (rolls back if saving fails)
    public synchronized void addIncident(RescueIncident incident) throws RescueException {
        if (incidents.containsKey(incident.getIncidentId()))
            throw new DuplicateIdException("Incident ID already exists: " + incident.getIncidentId());
        incidents.put(incident.getIncidentId(), incident);
        try {
            fileManager.saveIncidents(incidentsFile, incidents.values());
        } catch (DataFileException e) {
            incidents.remove(incident.getIncidentId());   // rollback
            throw e;
        }
    }

    // Finds an incident by ID (case-insensitive) or throws an error if missing
    public synchronized RescueIncident findIncident(String incidentId) throws IncidentNotFoundException {
        RescueIncident i = incidentId == null ? null : incidents.get(incidentId.trim().toUpperCase());
        if (i == null) throw new IncidentNotFoundException("No incident with ID '" + incidentId + "'");
        return i;
    }

    public synchronized List<RescueIncident> getAllIncidents() { return new ArrayList<>(incidents.values()); }

    // Returns all pending incidents sorted from highest priority score to lowest
    public synchronized List<RescueIncident> getPendingIncidents() {
        List<RescueIncident> list = new ArrayList<>();
        for (RescueIncident i : incidents.values()) if (i.isPending()) list.add(i);
        list.sort(Comparator.comparingInt(RescueIncident::getPriorityScore).reversed()
                .thenComparing(RescueIncident::getIncidentId));
        return list;
    }

    // Recalculates the priority score for an existing incident
    public synchronized void reassessPriority(String incidentId) throws RescueException {
        calculator.assess(findIncident(incidentId));
    }

    // --- Team Management ---
    // Adds a new rescue team and saves to file (rolls back if saving fails)
    public synchronized void registerTeam(RescueTeam team) throws RescueException {
        if (teams.containsKey(team.getTeamId()))
            throw new DuplicateIdException("Team ID already exists: " + team.getTeamId());
        teams.put(team.getTeamId(), team);
        try {
            fileManager.saveTeams(teamsFile, teams.values());
        } catch (DataFileException e) {
            teams.remove(team.getTeamId());                // rollback
            throw e;
        }
        LOG.info("Team registered: " + team.getTeamId());
    }

    // Finds a team by ID (case-insensitive) or throws an error if missing
    public synchronized RescueTeam findTeam(String teamId) throws TeamNotFoundException {
        RescueTeam t = teamId == null ? null : teams.get(teamId.trim().toUpperCase());
        if (t == null) throw new TeamNotFoundException("No team with ID '" + teamId + "'");
        return t;
    }

    public synchronized List<RescueTeam> getAllTeams() { return new ArrayList<>(teams.values()); }

    // Finds and ranks available teams qualified to handle the given incident
    public synchronized List<RescueTeam> searchAvailableTeams(String incidentId) throws RescueException {
        RescueIncident incident = findIncident(incidentId);
        return matcher.findSuitableTeams(incident, teams.values());
    }

    // --- Team Assignment ---
    // Checks team eligibility, assigns them to the incident, and saves changes
    public synchronized void assignTeam(String incidentId, String teamId) throws RescueException {
        RescueIncident incident = findIncident(incidentId);
        RescueTeam team = findTeam(teamId);
        if (!incident.isPending())
            throw new InvalidIncidentException("Incident " + incident.getIncidentId()
                    + " is not pending (status " + incident.getStatus() + ")");
        if (!team.isAvailable())
            throw new TeamUnavailableException("Team " + team.getTeamId() + " is not available (status "
                    + team.getStatus() + ", workload " + team.getCurrentIncidents() + "/" + team.getMaxIncidents() + ")");
        if (!team.hasEquipment(incident.getRequiredEquipment()))
            throw new MissingEquipmentException("Team " + team.getTeamId()
                    + " lacks required equipment " + incident.getRequiredEquipment());
        if (!team.canHandle(incident.getAnimal()))
            throw new InvalidTeamException("Team " + team.getTeamId() + " does not handle "
                    + incident.getAnimal().getCategory() + "s");
        team.assignIncident();
        incident.assignTeam(team);
        try {
            saveData();
        } catch (DataFileException e) {
            incident.clearAssignment();                      // rollback
            team.completeIncident();
            throw e;
        }
        LOG.info("Team " + team.getTeamId() + " assigned to " + incident.getIncidentId());
    }

    // --- Status Updates ---
    // Validates the status transition, updates the incident, and frees the team if completed
    public synchronized void updateStatus(String incidentId, IncidentStatus newStatus) throws RescueException {
        RescueIncident incident = findIncident(incidentId);
        IncidentStatus old = incident.getStatus();
        boolean allowed = (old == IncidentStatus.ASSIGNED
                && (newStatus == IncidentStatus.IN_PROGRESS || newStatus == IncidentStatus.COMPLETED))
                || (old == IncidentStatus.IN_PROGRESS && newStatus == IncidentStatus.COMPLETED);
        if (!allowed)
            throw new InvalidIncidentException("Cannot change status from " + old + " to " + newStatus
                    + (old == IncidentStatus.PENDING_ASSIGNMENT ? " (assign a team first)" : ""));
        RescueTeam team = incident.getAssignedTeam();
        incident.updateStatus(newStatus);
        if (newStatus == IncidentStatus.COMPLETED && team != null) team.completeIncident();
        try {
            saveData();
        } catch (DataFileException e) {
            incident.updateStatus(old);                      // rollback
            if (newStatus == IncidentStatus.COMPLETED && team != null) {
                try { team.assignIncident(); } catch (TeamUnavailableException ignored) { }
            }
            throw e;
        }
        LOG.info("Incident " + incident.getIncidentId() + " status " + old + " -> " + newStatus);
    }

    // --- Reporting ---
    // Generates a text summary of all incidents and saves it to the report file
    public synchronized String generateReport() throws DataFileException {
        StringBuilder sb = new StringBuilder();
        sb.append("URBAN WILDLIFE RESCUE - INCIDENT REPORT\n");
        sb.append("Generated: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        sb.append("=".repeat(60)).append("\n");
        List<RescueIncident> completed = new ArrayList<>(), pending = new ArrayList<>(), active = new ArrayList<>();
        for (RescueIncident i : incidents.values()) {
            if (i.getStatus() == IncidentStatus.COMPLETED) completed.add(i);
            else if (i.isPending()) pending.add(i);
            else active.add(i);
        }
        pending.sort(Comparator.comparingInt(RescueIncident::getPriorityScore).reversed());
        section(sb, "COMPLETED INCIDENTS", completed);
        section(sb, "PENDING INCIDENTS (awaiting a team, most urgent first)", pending);
        section(sb, "ASSIGNED / IN PROGRESS", active);
        sb.append("\nTotals: ").append(completed.size()).append(" completed, ").append(pending.size())
          .append(" pending, ").append(active.size()).append(" active\n");
        String text = sb.toString();
        fileManager.writeReport(reportFile, text);
        LOG.info("Report generated: " + reportFile);
        return text;
    }

    // Helper to format a single category section in the report
    private void section(StringBuilder sb, String title, List<RescueIncident> list) {
        sb.append("\n").append(title).append(" (").append(list.size()).append(")\n").append("-".repeat(60)).append("\n");
        if (list.isEmpty()) sb.append("  none\n");
        for (RescueIncident i : list) {
            sb.append("  ").append(i).append(i.getAssignedTeam() == null ? "" : "  [team " + i.getAssignedTeam().getTeamId() + "]").append("\n");
        }
    }
}
