package model;

import exception.InvalidTeamException;
import exception.TeamUnavailableException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

// Represents a wildlife rescue team, its capabilities, and its current workload
public class RescueTeam {
    private final String teamId;
    private final List<String> members;
    private final List<String> animalCategories;   // lower case: bird, reptile, mammal
    private final List<String> skills;             // lower case
    private final List<Equipment> equipment;
    private final int maxIncidents;
    private TeamStatus status;
    private int currentIncidents;

    // Validates and initializes a new rescue team
    public RescueTeam(String teamId, List<String> members, List<String> animalCategories,
                      List<String> skills, List<Equipment> equipment, TeamStatus status,
                      int maxIncidents, int currentIncidents) throws InvalidTeamException {
        if (teamId == null || teamId.isBlank()) throw new InvalidTeamException("Team ID must not be empty");
        if (members == null || members.isEmpty()) throw new InvalidTeamException("A team needs at least one member");
        if (animalCategories == null || animalCategories.isEmpty())
            throw new InvalidTeamException("A team needs at least one animal category");
        if (status == null) throw new InvalidTeamException("Team status is missing");
        if (maxIncidents < 1) throw new InvalidTeamException("Max simultaneous incidents must be at least 1");
        if (currentIncidents < 0 || currentIncidents > maxIncidents)
            throw new InvalidTeamException("Current incidents must be between 0 and " + maxIncidents);
        for (String c : animalCategories) {
            String k = c.trim().toLowerCase(Locale.ROOT);
            if (!(k.equals("bird") || k.equals("reptile") || k.equals("mammal")))
                throw new InvalidTeamException("Invalid animal category '" + c + "' for team " + teamId);
        }
        this.teamId = teamId.trim();
        this.members = new ArrayList<>(members);
        this.animalCategories = lower(animalCategories);
        this.skills = skills == null ? new ArrayList<>() : lower(skills);
        this.equipment = equipment == null ? new ArrayList<>() : new ArrayList<>(equipment);
        this.status = status;
        this.maxIncidents = maxIncidents;
        this.currentIncidents = currentIncidents;
    }

    // Helper to trim and convert a list of strings to lowercase
    private static List<String> lower(List<String> in) {
        List<String> out = new ArrayList<>();
        for (String s : in) out.add(s.trim().toLowerCase(Locale.ROOT));
        return out;
    }

    // Standard getters
    public String getTeamId() { return teamId; }
    public List<String> getMembers() { return Collections.unmodifiableList(members); }
    public List<String> getAnimalCategories() { return Collections.unmodifiableList(animalCategories); }
    public List<String> getSkills() { return Collections.unmodifiableList(skills); }
    public List<Equipment> getEquipment() { return Collections.unmodifiableList(equipment); }
    public int getMaxIncidents() { return maxIncidents; }
    public synchronized TeamStatus getStatus() { return status; }
    public synchronized int getCurrentIncidents() { return currentIncidents; }

    // Checks if the team is qualified to handle this type of animal
    public boolean canHandle(Animal animal) {
        return animalCategories.contains(animal.getCategory());
    }

    // Checks if the team has all the required skills
    public boolean hasSkills(List<String> required) {
        return skills.containsAll(required);
    }

    // Checks if the team has all the required equipment
    public boolean hasEquipment(List<Equipment> required) {
        return equipment.containsAll(required);
    }

    // Checks if the team is marked AVAILABLE and has capacity for another incident
    public synchronized boolean isAvailable() {
        return status == TeamStatus.AVAILABLE && currentIncidents < maxIncidents;
    }

    // Assigns a new incident to the team and marks them ASSIGNED if at full capacity
    public synchronized void assignIncident() throws TeamUnavailableException {
        if (!isAvailable())
            throw new TeamUnavailableException("Team " + teamId + " is not available (status "
                    + status + ", workload " + currentIncidents + "/" + maxIncidents + ")");
        currentIncidents++;
        if (currentIncidents >= maxIncidents) status = TeamStatus.ASSIGNED;
    }

    // Frees up one incident slot and sets status back to AVAILABLE if below max capacity
    public synchronized void completeIncident() {
        if (currentIncidents > 0) currentIncidents--;
        if (status == TeamStatus.ASSIGNED && currentIncidents < maxIncidents) status = TeamStatus.AVAILABLE;
    }

    // Formats team details into a single-line summary for list displays
    @Override
    public String toString() {
        return String.format("%-6s %-11s %d/%d  members=%s  categories=%s  skills=%s  equipment=%s",
                teamId, status, currentIncidents, maxIncidents, members, animalCategories, skills, equipment);
    }
}
