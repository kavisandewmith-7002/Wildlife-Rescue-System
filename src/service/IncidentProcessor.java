package service;

import model.RescueTeam;
import util.AppLogger;

import java.util.List;
import java.util.logging.Logger;

// Background worker task that recalculates an incident's priority and finds suitable teams
public class IncidentProcessor implements Runnable {
    private static final Logger LOG = AppLogger.get();
    private final IncidentManager manager;
    private final String incidentId;

    // Initializes the task with the shared manager and target incident ID
    public IncidentProcessor(IncidentManager manager, String incidentId) {
        this.manager = manager;
        this.incidentId = incidentId;
    }

    // Executes priority reassessment and team search when run by a thread
    @Override
    public void run() {
        String thread = Thread.currentThread().getName();
        try {
            manager.reassessPriority(incidentId);
            List<RescueTeam> found = manager.searchAvailableTeams(incidentId);
            String msg = "[" + thread + "] " + incidentId + ": priority recalculated, "
                    + (found.isEmpty() ? "no suitable team -> stays PENDING_ASSIGNMENT"
                                       : found.size() + " suitable team(s), best = " + found.get(0).getTeamId());
            System.out.println(msg);
            LOG.info(msg);
        } catch (Exception e) {
            LOG.severe("[" + thread + "] failed for " + incidentId + ": " + e.getMessage());
            System.out.println("[" + thread + "] " + incidentId + " failed: " + e.getMessage());
        }
    }
}
