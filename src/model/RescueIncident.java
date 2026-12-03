package model;

import exception.InvalidIncidentException;
import exception.InvalidPriorityException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Represents a single wildlife rescue incident and tracks its priority, status, and assigned team
public class RescueIncident {
    private final String incidentId;
    private final Reporter reporter;
    private final Animal animal;                 // composition: the incident owns its animal
    private final String location;
    private final int animalCount;
    private final boolean immediateDanger;
    private final List<Equipment> requiredEquipment;

    private int priorityScore;
    private PriorityLevel priorityLevel = PriorityLevel.LOW;
    private IncidentStatus status = IncidentStatus.PENDING_ASSIGNMENT;
    private RescueTeam assignedTeam;             // 0..1

    // Validates and initializes a new rescue incident
    public RescueIncident(String incidentId, Reporter reporter, Animal animal, String location,
                          int animalCount, boolean immediateDanger, List<Equipment> requiredEquipment)
            throws InvalidIncidentException {
        if (incidentId == null || incidentId.isBlank())
            throw new InvalidIncidentException("Incident ID must not be empty");
        if (reporter == null) throw new InvalidIncidentException("Reporter is missing");
        if (animal == null) throw new InvalidIncidentException("Animal is missing");
        if (location == null || location.isBlank())
            throw new InvalidIncidentException("Location is missing");
        if (animalCount < 1)
            throw new InvalidIncidentException("Number of animals must be at least 1");
        this.incidentId = incidentId.trim();
        this.reporter = reporter;
        this.animal = animal;
        this.location = location.trim();
        this.animalCount = animalCount;
        this.immediateDanger = immediateDanger;
        this.requiredEquipment = requiredEquipment == null
                ? new ArrayList<>() : new ArrayList<>(requiredEquipment);
    }

    // Standard getters
    public String getIncidentId() { return incidentId; }
    public Reporter getReporter() { return reporter; }
    public Animal getAnimal() { return animal; }
    public String getLocation() { return location; }
    public int getAnimalCount() { return animalCount; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public List<Equipment> getRequiredEquipment() { return Collections.unmodifiableList(requiredEquipment); }
    public int getPriorityScore() { return priorityScore; }
    public PriorityLevel getPriorityLevel() { return priorityLevel; }
    public IncidentStatus getStatus() { return status; }
    public RescueTeam getAssignedTeam() { return assignedTeam; }

    // Determines the required rescue skills based on the animal's condition
    public List<String> getRequiredSkills() {
        switch (animal.getCondition()) {
            case INJURED:   return List.of("first aid");
            case TRAPPED:   return List.of("trapped rescue");
            case ABANDONED: return List.of("animal care");
            default:        return List.of("relocation");
        }
    }

    // Validates and updates the incident's priority score (0-100) and level
    public synchronized void setPriority(int score, PriorityLevel level) throws InvalidPriorityException {
        if (score < 0 || score > 100)
            throw new InvalidPriorityException("Priority score must be 0-100 but was " + score);
        if (level == null) throw new InvalidPriorityException("Priority level is missing");
        this.priorityScore = score;
        this.priorityLevel = level;
    }

    // Checks if the incident is still waiting for a team
    public boolean isPending() { return status == IncidentStatus.PENDING_ASSIGNMENT; }

    // Assigns a rescue team and marks the incident as ASSIGNED
    public void assignTeam(RescueTeam team) {
        this.assignedTeam = team;
        this.status = IncidentStatus.ASSIGNED;
    }

    // Unassigns the team and resets status to pending (used if saving fails)
    public void clearAssignment() {
        this.assignedTeam = null;
        this.status = IncidentStatus.PENDING_ASSIGNMENT;
    }

    // Updates the current progress status of the incident
    public void updateStatus(IncidentStatus newStatus) { this.status = newStatus; }

    // Restores saved priority, status, and team data when loading from a file
    public void restore(int score, PriorityLevel level, IncidentStatus status, RescueTeam team)
            throws InvalidPriorityException {
        setPriority(score, level);
        this.status = status;
        this.assignedTeam = team;
    }

    // Formats all incident details into a readable multi-line summary
    public String toDetailString() {
        return "Incident ID      : " + incidentId + "\n"
             + "Reporter         : " + reporter.getName() + " (" + reporter.getContactDetails() + ")\n"
             + "Animal           : " + animal + "\n"
             + "Number of animals: " + animalCount + "\n"
             + "Location         : " + location + "\n"
             + "Immediate danger : " + (immediateDanger ? "YES" : "no") + "\n"
             + "Required equip.  : " + (requiredEquipment.isEmpty() ? "none" : requiredEquipment) + "\n"
             + "Priority         : " + priorityScore + " (" + priorityLevel + ")\n"
             + "Status           : " + status + "\n"
             + "Assigned team    : " + (assignedTeam == null ? "-" : assignedTeam.getTeamId());
    }

    // Formats a single-line summary for table/list displays
    @Override
    public String toString() {
        return String.format("%-9s %-8s %3d  %-18s %-14s %s", incidentId, priorityLevel, priorityScore,
                status, animal.getSpecies(), location);
    }
}
