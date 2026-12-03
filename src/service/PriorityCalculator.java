package service;

import exception.InvalidPriorityException;
import model.PriorityLevel;
import model.RescueIncident;

import java.util.Locale;

// Calculates the urgency score (0-100) and priority level for a rescue incident
public class PriorityCalculator {
    // Keywords that indicate a dangerous location
    private static final String[] HAZARD_WORDS = {"road", "highway", "rooftop", "roof", "river",
            "drain", "railway", "construction", "bridge", "traffic"};

    // Calculates a priority score based on condition, danger, animal count, location, and risk
    public int calculateScore(RescueIncident incident) throws InvalidPriorityException {
        if (incident == null || incident.getAnimal() == null)
            throw new InvalidPriorityException("Cannot calculate priority: incident data is missing");
        int score = incident.getAnimal().getCondition().getSeverityPoints();
        if (incident.isImmediateDanger()) score += 30;
        score += Math.min(incident.getAnimalCount(), 5) * 4;
        if (isHazardousLocation(incident.getLocation())) score += 10;
        score += incident.getAnimal().getRiskFactor() * 2;
        return Math.min(score, 100);
    }

    // Maps a numeric score to a PriorityLevel category
    public PriorityLevel determineLevel(int score) throws InvalidPriorityException {
        if (score < 0 || score > 100)
            throw new InvalidPriorityException("Priority score must be 0-100 but was " + score);
        if (score >= 80) return PriorityLevel.CRITICAL;
        if (score >= 60) return PriorityLevel.HIGH;
        if (score >= 35) return PriorityLevel.MEDIUM;
        return PriorityLevel.LOW;
    }

    // Calculates both score and level, then saves them onto the incident
    public void assess(RescueIncident incident) throws InvalidPriorityException {
        int score = calculateScore(incident);
        incident.setPriority(score, determineLevel(score));
    }

    // Checks if the location text contains any high-risk hazard keywords
    private boolean isHazardousLocation(String location) {
        String lower = location.toLowerCase(Locale.ROOT);
        for (String w : HAZARD_WORDS) if (lower.contains(w)) return true;
        return false;
    }
}
