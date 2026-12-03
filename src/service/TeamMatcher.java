package service;

import model.RescueIncident;
import model.RescueTeam;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

// Finds and ranks rescue teams that qualify to handle a specific incident
public class TeamMatcher {

    // Filters for available, qualified teams and sorts them from best match to lowest
    public List<RescueTeam> findSuitableTeams(RescueIncident incident, Collection<RescueTeam> teams) {
        List<RescueTeam> result = new ArrayList<>();
        for (RescueTeam t : teams) {
            if (t.isAvailable()
                    && t.canHandle(incident.getAnimal())
                    && t.hasSkills(incident.getRequiredSkills())
                    && t.hasEquipment(incident.getRequiredEquipment())) {
                result.add(t);
            }
        }
        // Sort by highest suitability score first, then alphabetically by team ID
        result.sort(Comparator
                .comparingInt((RescueTeam t) -> calculateSuitability(t, incident)).reversed()
                .thenComparing(RescueTeam::getTeamId));
        return result;
    }

    // Scores a team based on available workload capacity (10 pts each) and matching skills (5 pts each)
    public int calculateSuitability(RescueTeam team, RescueIncident incident) {
        int spare = team.getMaxIncidents() - team.getCurrentIncidents();
        int skillMatches = 0;
        for (String s : incident.getRequiredSkills()) if (team.getSkills().contains(s)) skillMatches++;
        return spare * 10 + skillMatches * 5;
    }
}
