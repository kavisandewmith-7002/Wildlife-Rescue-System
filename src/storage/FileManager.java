package storage;

import exception.DataFileException;
import exception.InvalidIncidentException;
import exception.RescueException;
import model.*;
import util.AppLogger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Logger;

// Handles reading and writing CSV data files and text reports
public class FileManager {
    private static final Logger LOG = AppLogger.get();
    public static final String INCIDENT_HEADER = "incidentId,reporterName,reporterContact,animalCategory,species,"
            + "condition,location,animalCount,immediateDanger,requiredEquipment,priorityScore,priorityLevel,"
            + "status,assignedTeamId";
    public static final String TEAM_HEADER = "teamId,members,animalCategories,skills,equipment,status,"
            + "maxIncidents,currentIncidents";

    private int lastSkippedRows = 0;

    // Returns how many invalid rows were skipped during the most recent file load
    public int getLastSkippedRows() { return lastSkippedRows; }

    // --- Teams ---
    // Reads rescue teams from a CSV file, skipping and logging any corrupted rows
    public List<RescueTeam> loadTeams(Path file) throws DataFileException {
        lastSkippedRows = 0;
        List<RescueTeam> teams = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Row row : readRows(file)) {
            try {
                String[] f = row.fields;
                if (f.length != 8) throw new IllegalArgumentException("expected 8 columns but found " + f.length);
                RescueTeam t = new RescueTeam(f[0], splitList(f[1]), splitList(f[2]), splitList(f[3]),
                        toEquipment(splitList(f[4])), TeamStatus.fromString(f[5]),
                        Integer.parseInt(f[6].trim()), Integer.parseInt(f[7].trim()));
                if (!seen.add(t.getTeamId()))
                    throw new IllegalArgumentException("duplicate team ID " + t.getTeamId());
                teams.add(t);
            } catch (RescueException | IllegalArgumentException e) {
                skip(file, row, e);
            }
        }
        LOG.info("Loaded " + teams.size() + " teams from " + file);
        return teams;
    }

    // Writes all rescue teams to a CSV file
    public void saveTeams(Path file, Collection<RescueTeam> teams) throws DataFileException {
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (RescueTeam t : teams) {
            lines.add(joinCsv(t.getTeamId(), String.join(";", t.getMembers()),
                    String.join(";", t.getAnimalCategories()), String.join(";", t.getSkills()),
                    equipmentToText(t.getEquipment()), t.getStatus().name(),
                    String.valueOf(t.getMaxIncidents()), String.valueOf(t.getCurrentIncidents())));
        }
        writeLines(file, lines);
    }

    // --- Incidents ---
    // Reads incidents from a CSV file and links them to existing rescue teams
    public List<RescueIncident> loadIncidents(Path file, Collection<RescueTeam> teams) throws DataFileException {
        lastSkippedRows = 0;
        Map<String, RescueTeam> byId = new HashMap<>();
        for (RescueTeam t : teams) byId.put(t.getTeamId(), t);
        List<RescueIncident> incidents = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Row row : readRows(file)) {
            try {
                String[] f = row.fields;
                if (f.length != 14) throw new IllegalArgumentException("expected 14 columns but found " + f.length);
                Reporter reporter = new Reporter(f[1], f[2]);
                Animal animal = Animal.create(f[3], f[4], Condition.fromString(f[5]));
                RescueIncident inc = new RescueIncident(f[0], reporter, animal, f[6],
                        Integer.parseInt(f[7].trim()), parseBoolean(f[8]), toEquipment(splitList(f[9])));
                RescueTeam team = null;
                if (!f[13].isBlank()) {
                    team = byId.get(f[13].trim());
                    if (team == null) throw new InvalidIncidentException("unknown team " + f[13]);
                }
                inc.restore(Integer.parseInt(f[10].trim()), PriorityLevel.fromString(f[11]),
                        IncidentStatus.fromString(f[12]), team);
                if (!seen.add(inc.getIncidentId()))
                    throw new IllegalArgumentException("duplicate incident ID " + inc.getIncidentId());
                incidents.add(inc);
            } catch (RescueException | IllegalArgumentException e) {
                skip(file, row, e);
            }
        }
        LOG.info("Loaded " + incidents.size() + " incidents from " + file);
        return incidents;
    }

    // Writes all incidents to a CSV file
    public void saveIncidents(Path file, Collection<RescueIncident> incidents) throws DataFileException {
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);
        for (RescueIncident i : incidents) {
            lines.add(joinCsv(i.getIncidentId(), i.getReporter().getName(), i.getReporter().getContactDetails(),
                    i.getAnimal().getCategory(), i.getAnimal().getSpecies(), i.getAnimal().getCondition().name(),
                    i.getLocation(), String.valueOf(i.getAnimalCount()), String.valueOf(i.isImmediateDanger()),
                    equipmentToText(i.getRequiredEquipment()), String.valueOf(i.getPriorityScore()),
                    i.getPriorityLevel().name(), i.getStatus().name(),
                    i.getAssignedTeam() == null ? "" : i.getAssignedTeam().getTeamId()));
        }
        writeLines(file, lines);
    }

    // --- Report ---
    // Writes the generated text report to a file
    public void writeReport(Path file, String text) throws DataFileException {
        writeLines(file, List.of(text));
    }

    // --- Helpers ---
    // Holds a parsed CSV row along with its original line number for error logging
    private static class Row {
        final int lineNumber; final String[] fields;
        Row(int n, String[] f) { lineNumber = n; fields = f; }
    }

    // Reads and parses all non-empty data rows from a file (returns empty list if file is missing)
    private List<Row> readRows(Path file) throws DataFileException {
        List<Row> rows = new ArrayList<>();
        if (!Files.exists(file)) {
            LOG.warning("File not found, starting empty: " + file);
            return rows;
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.severe("Cannot read " + file + ": " + e.getMessage());
            throw new DataFileException("Cannot read file " + file + ": " + e.getMessage(), e);
        }
        for (int i = 1; i < lines.size(); i++) {          // line 0 is the header
            if (lines.get(i).isBlank()) continue;
            try {
                rows.add(new Row(i + 1, parseCsvLine(lines.get(i))));
            } catch (IllegalArgumentException e) {
                lastSkippedRows++;
                LOG.warning("Skipped " + file.getFileName() + " line " + (i + 1) + ": " + e.getMessage());
            }
        }
        return rows;
    }

    // Logs a warning and increments the skipped row counter
    private void skip(Path file, Row row, Exception e) {
        lastSkippedRows++;
        LOG.warning("Skipped " + file.getFileName() + " line " + row.lineNumber + ": " + e.getMessage());
    }

    // Creates parent folders if needed and writes lines to a file
    private void writeLines(Path file, List<String> lines) throws DataFileException {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
            LOG.fine("Wrote " + file);
        } catch (IOException e) {
            LOG.severe("Cannot write " + file + ": " + e.getMessage());
            throw new DataFileException("Cannot write file " + file + ": " + e.getMessage(), e);
        }
    }

    // Splits a single CSV line into fields while respecting quotes and escaped quotes
    static String[] parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else inQuotes = false;
                } else cur.append(c);
            } else if (c == '"') inQuotes = true;
            else if (c == ',') { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        if (inQuotes) throw new IllegalArgumentException("unterminated quote");
        out.add(cur.toString());
        return out.toArray(new String[0]);
    }

    // Wraps a value in quotes if it contains commas, quotes, or newlines
    static String escape(String v) {
        if (v.contains(",") || v.contains("\"") || v.contains("\n"))
            return "\"" + v.replace("\"", "\"\"") + "\"";
        return v;
    }

    // Escapes and joins multiple values into a single CSV line
    private static String joinCsv(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) { if (i > 0) sb.append(','); sb.append(escape(values[i])); }
        return sb.toString();
    }

    // Splits a semicolon-separated string into a list of trimmed items
    private static List<String> splitList(String text) {
        List<String> out = new ArrayList<>();
        for (String p : text.split(";")) if (!p.isBlank()) out.add(p.trim());
        return out;
    }

    // Converts a list of equipment names into Equipment objects
    private static List<Equipment> toEquipment(List<String> names) {
        List<Equipment> out = new ArrayList<>();
        for (String n : names) out.add(new Equipment(n));
        return out;
    }

    // Converts a list of Equipment objects into a semicolon-separated string
    private static String equipmentToText(List<Equipment> list) {
        List<String> names = new ArrayList<>();
        for (Equipment e : list) names.add(e.getName());
        return String.join(";", names);
    }

    // Strictly parses "true" or "false" text into a boolean
    private static boolean parseBoolean(String s) {
        String t = s.trim().toLowerCase();
        if (t.equals("true")) return true;
        if (t.equals("false")) return false;
        throw new IllegalArgumentException("invalid boolean '" + s + "'");
    }
}
