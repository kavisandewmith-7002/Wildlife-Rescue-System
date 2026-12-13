package tests;

import exception.*;
import model.*;
import service.*;
import storage.FileManager;
import util.AppLogger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

// Plain-Java test runner (no JUnit needed). Run: java -cp out tests.TestRunner
public class TestRunner {
    interface Check { void run() throws Exception; }

    static int passed = 0, failed = 0;

    static void test(String id, String name, Check c) {
        try { c.run(); passed++; System.out.println("PASS  " + id + "  " + name); }
        catch (Throwable t) { failed++; System.out.println("FAIL  " + id + "  " + name + "  -> " + t); }
    }
    static void check(boolean cond, String msg) { if (!cond) throw new AssertionError(msg); }
    static void throwsEx(Class<? extends Throwable> type, Check c) {
        try { c.run(); } catch (Throwable t) {
            if (type.isInstance(t)) return;
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }

    static Path tmp() throws Exception { return Files.createTempDirectory("rescue-test"); }
    static List<Equipment> eq(String... n) { return Arrays.stream(n).map(Equipment::new).toList(); }
    static RescueTeam team(String id, String cat, TeamStatus st, int max, String... equip) throws Exception {
        return new RescueTeam(id, List.of("A"), List.of(cat), List.of("first aid", "trapped rescue", "animal care", "relocation"),
                eq(equip), st, max, 0);
    }
    static RescueIncident incident(String id, String cat, String cond, String loc, int n, boolean danger, String... equip) throws Exception {
        return new RescueIncident(id, new Reporter("Ann", "0771"), Animal.create(cat, "x", Condition.fromString(cond)),
                loc, n, danger, eq(equip));
    }
    static IncidentManager manager(Path dir) { return new IncidentManager(dir, new FileManager()); }

    public static void main(String[] args) throws Exception {
        AppLogger.init(Path.of("logs", "test.log"));
        PriorityCalculator calc = new PriorityCalculator();
        TeamMatcher matcher = new TeamMatcher();

        // Priority
        test("T01", "Injured bird, danger, 1 animal, road -> CRITICAL", () -> {
            RescueIncident i = incident("I1", "bird", "injured", "Galle Road", 1, true);
            calc.assess(i);   // 40+30+4+10+2 = 86
            check(i.getPriorityScore() == 86, "score " + i.getPriorityScore());
            check(i.getPriorityLevel() == PriorityLevel.CRITICAL, "level");
        });
        test("T02", "Displaced bird, no danger, quiet place -> LOW", () -> {
            RescueIncident i = incident("I2", "bird", "displaced", "Garden", 1, false);
            calc.assess(i);   // 10+0+4+0+2 = 16
            check(i.getPriorityScore() == 16 && i.getPriorityLevel() == PriorityLevel.LOW, "got " + i.getPriorityScore());
        });
        test("T03", "Score is capped at 100", () -> {
            RescueIncident i = incident("I3", "mammal", "injured", "Highway bridge", 9, true);
            check(calc.calculateScore(i) == 100, "cap");
        });
        test("T04", "Level boundaries 80/60/35", () -> {
            check(calc.determineLevel(80) == PriorityLevel.CRITICAL, "80");
            check(calc.determineLevel(79) == PriorityLevel.HIGH, "79");
            check(calc.determineLevel(60) == PriorityLevel.HIGH, "60");
            check(calc.determineLevel(59) == PriorityLevel.MEDIUM, "59");
            check(calc.determineLevel(35) == PriorityLevel.MEDIUM, "35");
            check(calc.determineLevel(34) == PriorityLevel.LOW, "34");
        });
        test("T05", "Invalid priority score rejected", () -> throwsEx(InvalidPriorityException.class, () -> calc.determineLevel(101)));
        test("T06", "Null incident rejected by calculator", () -> throwsEx(InvalidPriorityException.class, () -> calc.calculateScore(null)));

        // Validation
        test("T07", "Invalid animal type rejected", () -> throwsEx(InvalidIncidentException.class,
                () -> Animal.create("dragon", "x", Condition.INJURED)));
        test("T08", "Missing location rejected", () -> throwsEx(InvalidIncidentException.class,
                () -> incident("I", "bird", "injured", "  ", 1, false)));
        test("T09", "Zero animals rejected", () -> throwsEx(InvalidIncidentException.class,
                () -> incident("I", "bird", "injured", "Park", 0, false)));
        test("T10", "Invalid condition rejected", () -> throwsEx(InvalidIncidentException.class, () -> Condition.fromString("sleepy")));
        test("T11", "Team with no members rejected", () -> throwsEx(InvalidTeamException.class,
                () -> new RescueTeam("T", List.of(), List.of("bird"), List.of(), List.of(), TeamStatus.AVAILABLE, 1, 0)));
        test("T12", "Team with max 0 rejected", () -> throwsEx(InvalidTeamException.class,
                () -> new RescueTeam("T", List.of("a"), List.of("bird"), List.of(), List.of(), TeamStatus.AVAILABLE, 0, 0)));
        test("T13", "Polymorphism: roles and risk differ", () -> {
            check(new Reporter("a", "b").getRole().equals("Reporter"), "reporter");
            check(new RescueCoordinator("a", "b", "C1").getRole().equals("Rescue Coordinator"), "coord");
            check(Animal.create("bird", "x", Condition.INJURED).getRiskFactor() < Animal.create("mammal", "x", Condition.INJURED).getRiskFactor(), "risk");
        });

        // Matching
        test("T14", "Matcher keeps only suitable teams", () -> {
            RescueIncident i = incident("I", "bird", "injured", "Park", 1, false, "net");
            List<RescueTeam> teams = List.of(
                    team("T1", "bird", TeamStatus.AVAILABLE, 2, "net"),
                    team("T2", "mammal", TeamStatus.AVAILABLE, 2, "net"),       // wrong animal
                    team("T3", "bird", TeamStatus.UNAVAILABLE, 2, "net"),       // unavailable
                    team("T4", "bird", TeamStatus.AVAILABLE, 2, "cage"));       // no net
            List<RescueTeam> r = matcher.findSuitableTeams(i, teams);
            check(r.size() == 1 && r.get(0).getTeamId().equals("T1"), "result " + r.size());
        });
        test("T15", "Matcher ranks by spare capacity", () -> {
            RescueIncident i = incident("I", "bird", "injured", "Park", 1, false);
            List<RescueTeam> r = matcher.findSuitableTeams(i, List.of(
                    team("T1", "bird", TeamStatus.AVAILABLE, 1), team("T2", "bird", TeamStatus.AVAILABLE, 3)));
            check(r.get(0).getTeamId().equals("T2"), "best " + r.get(0).getTeamId());
        });
        test("T16", "No suitable team -> empty list (stays pending)", () -> {
            RescueIncident i = incident("I", "bird", "injured", "Park", 1, false);
            check(matcher.findSuitableTeams(i, List.of()).isEmpty(), "should be empty");
            check(i.isPending(), "still pending");
        });

        // Manager: report / assign / status
        test("T17", "Report incident gets unique ID, priority, pending status", () -> {
            IncidentManager m = manager(tmp());
            RescueIncident i = m.reportIncident("Ann", "0771", "bird", "Owl", "injured", "Galle Road", 1, true, List.of());
            check(i.getIncidentId().equals("INC-0001"), "id " + i.getIncidentId());
            check(i.getPriorityLevel() == PriorityLevel.CRITICAL && i.isPending(), "priority/status");
        });
        test("T18", "Assign team works and updates workload", () -> {
            IncidentManager m = manager(tmp());
            m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 2, "net"));
            m.reportIncident("Ann", "0771", "bird", "Owl", "injured", "Park", 1, false, List.of("net"));
            m.assignTeam("INC-0001", "T1");
            check(m.findIncident("INC-0001").getStatus() == IncidentStatus.ASSIGNED, "status");
            check(m.findTeam("T1").getCurrentIncidents() == 1, "workload");
        });
        test("T19", "Assigning an unavailable team fails", () -> {
            IncidentManager m = manager(tmp());
            m.registerTeam(team("T1", "bird", TeamStatus.UNAVAILABLE, 2));
            m.reportIncident("Ann", "0771", "bird", "Owl", "injured", "Park", 1, false, List.of());
            throwsEx(TeamUnavailableException.class, () -> m.assignTeam("INC-0001", "T1"));
            check(m.findIncident("INC-0001").isPending(), "must stay pending");
        });
        test("T20", "Assigning a team without required equipment fails", () -> {
            IncidentManager m = manager(tmp());
            m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 2, "cage"));
            m.reportIncident("Ann", "0771", "bird", "Owl", "injured", "Park", 1, false, List.of("net"));
            throwsEx(MissingEquipmentException.class, () -> m.assignTeam("INC-0001", "T1"));
        });
        test("T21", "Team at max workload becomes ASSIGNED and cannot take more", () -> {
            IncidentManager m = manager(tmp());
            m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 1));
            m.reportIncident("A", "1", "bird", "Owl", "injured", "Park", 1, false, List.of());
            m.reportIncident("B", "2", "bird", "Owl", "injured", "Park", 1, false, List.of());
            m.assignTeam("INC-0001", "T1");
            check(m.findTeam("T1").getStatus() == TeamStatus.ASSIGNED, "team status");
            throwsEx(TeamUnavailableException.class, () -> m.assignTeam("INC-0002", "T1"));
        });
        test("T22", "Unknown incident / team IDs rejected", () -> {
            IncidentManager m = manager(tmp());
            m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 1));
            throwsEx(IncidentNotFoundException.class, () -> m.findIncident("INC-9999"));
            throwsEx(TeamNotFoundException.class, () -> m.findTeam("T99"));
        });
        test("T23", "Duplicate team ID rejected", () -> {
            IncidentManager m = manager(tmp());
            m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 1));
            throwsEx(DuplicateIdException.class, () -> m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 1)));
        });
        test("T24", "Duplicate incident ID rejected", () -> {
            IncidentManager m = manager(tmp());
            m.addIncident(incident("DUP", "bird", "injured", "Park", 1, false));
            throwsEx(DuplicateIdException.class, () -> m.addIncident(incident("DUP", "bird", "injured", "Park", 1, false)));
        });
        test("T25", "Status flow: assigned -> in progress -> completed frees the team", () -> {
            IncidentManager m = manager(tmp());
            m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 1));
            m.reportIncident("A", "1", "bird", "Owl", "injured", "Park", 1, false, List.of());
            m.assignTeam("INC-0001", "T1");
            m.updateStatus("INC-0001", IncidentStatus.IN_PROGRESS);
            m.updateStatus("INC-0001", IncidentStatus.COMPLETED);
            check(m.findTeam("T1").getStatus() == TeamStatus.AVAILABLE, "team freed");
            check(m.findTeam("T1").getCurrentIncidents() == 0, "workload 0");
        });
        test("T26", "Invalid status jump (pending -> completed) rejected", () -> {
            IncidentManager m = manager(tmp());
            m.reportIncident("A", "1", "bird", "Owl", "injured", "Park", 1, false, List.of());
            throwsEx(InvalidIncidentException.class, () -> m.updateStatus("INC-0001", IncidentStatus.COMPLETED));
        });

        // Files
        test("T27", "CSV round trip keeps all data (including commas and quotes)", () -> {
            Path dir = tmp();
            IncidentManager m = manager(dir);
            m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 2, "net"));
            m.reportIncident("Ann, Jr.", "0771", "bird", "Owl", "injured", "Road, \"Old\" Bridge", 2, true, List.of("net"));
            m.assignTeam("INC-0001", "T1");
            IncidentManager m2 = manager(dir);
            m2.loadData();
            RescueIncident i = m2.findIncident("INC-0001");
            check(i.getReporter().getName().equals("Ann, Jr."), "name");
            check(i.getLocation().equals("Road, \"Old\" Bridge"), "location");
            check(i.getStatus() == IncidentStatus.ASSIGNED && i.getAssignedTeam().getTeamId().equals("T1"), "assignment");
            check(i.getPriorityScore() == m.findIncident("INC-0001").getPriorityScore(), "score");
            check(m2.findTeam("T1").getCurrentIncidents() == 1, "team workload");
            RescueIncident n = m2.reportIncident("B", "2", "bird", "Owl", "injured", "Park", 1, false, List.of());
            check(n.getIncidentId().equals("INC-0002"), "counter continues: " + n.getIncidentId());
        });
        test("T28", "Missing files -> empty system, no crash", () -> {
            IncidentManager m = manager(tmp());
            m.loadData();
            check(m.getAllIncidents().isEmpty() && m.getAllTeams().isEmpty(), "empty");
        });
        test("T29", "Invalid CSV rows are skipped, valid rows still load", () -> {
            Path dir = tmp();
            Files.writeString(dir.resolve("teams.csv"), FileManager.TEAM_HEADER + "\n"
                    + "T1,Asha,bird,first aid,net,AVAILABLE,2,0\n"
                    + "BROKEN ROW\n"
                    + "T2,Ben,bird,first aid,net,FLYING,2,0\n"     // bad status
                    + "T3,Cy,bird,first aid,net,AVAILABLE,x,0\n"    // bad number
                    + "T1,Dup,bird,first aid,net,AVAILABLE,2,0\n"); // duplicate ID
            FileManager fm = new FileManager();
            List<RescueTeam> teams = fm.loadTeams(dir.resolve("teams.csv"));
            check(teams.size() == 1, "loaded " + teams.size());
            check(fm.getLastSkippedRows() == 4, "skipped " + fm.getLastSkippedRows());
        });
        test("T30", "Duplicate incident IDs in CSV: second row skipped", () -> {
            Path dir = tmp();
            String row = "INC-0001,Ann,0771,bird,Owl,INJURED,Park,1,false,,50,MEDIUM,PENDING_ASSIGNMENT,\n";
            Files.writeString(dir.resolve("incidents.csv"), FileManager.INCIDENT_HEADER + "\n" + row + row
                    + "INC-0002,Ann,0771,dragon,Owl,INJURED,Park,1,false,,50,MEDIUM,PENDING_ASSIGNMENT,\n"); // invalid animal
            FileManager fm = new FileManager();
            check(fm.loadIncidents(dir.resolve("incidents.csv"), List.of()).size() == 1, "one valid row");
            check(fm.getLastSkippedRows() == 2, "skipped " + fm.getLastSkippedRows());
        });
        test("T31", "Unreadable file (a directory) -> DataFileException", () -> {
            Path dir = tmp();
            Files.createDirectory(dir.resolve("teams.csv"));
            throwsEx(DataFileException.class, () -> new FileManager().loadTeams(dir.resolve("teams.csv")));
        });
        test("T32", "Write failure -> DataFileException and rollback", () -> {
            Path dir = tmp();
            Path blocker = dir.resolve("blocker");
            Files.writeString(blocker, "I am a file, not a folder");
            IncidentManager m = new IncidentManager(blocker, new FileManager());   // cannot write inside a file
            throwsEx(DataFileException.class, () -> m.reportIncident("A", "1", "bird", "Owl", "injured", "Park", 1, false, List.of()));
            check(m.getAllIncidents().isEmpty(), "incident must be rolled back");
        });

        // Report
        test("T33", "Report lists completed and pending incidents and writes a file", () -> {
            Path dir = tmp();
            IncidentManager m = manager(dir);
            m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 2));
            m.reportIncident("A", "1", "bird", "Owl", "injured", "Park", 1, false, List.of());
            m.reportIncident("B", "2", "bird", "Crow", "abandoned", "Park", 1, false, List.of());
            m.assignTeam("INC-0001", "T1");
            m.updateStatus("INC-0001", IncidentStatus.COMPLETED);
            String r = m.generateReport();
            check(r.contains("COMPLETED INCIDENTS (1)") && r.contains("PENDING INCIDENTS") && r.contains("INC-0002"), "content");
            check(Files.exists(dir.resolve("rescue_report.txt")), "file written");
        });

        // Concurrency
        test("T34", "50 concurrent reports -> 50 unique IDs, none lost", () -> {
            IncidentManager m = manager(tmp());
            ExecutorService pool = Executors.newFixedThreadPool(8);
            List<Future<String>> fs = new ArrayList<>();
            for (int k = 0; k < 50; k++) {
                fs.add(pool.submit(() -> m.reportIncident("A", "1", "bird", "Owl", "injured", "Park", 1, false, List.of()).getIncidentId()));
            }
            Set<String> ids = new HashSet<>();
            for (Future<String> f : fs) ids.add(f.get());
            pool.shutdown();
            check(ids.size() == 50, "unique ids " + ids.size());
            check(m.getAllIncidents().size() == 50, "stored " + m.getAllIncidents().size());
        });
        test("T35", "Concurrent assignment never exceeds team workload", () -> {
            IncidentManager m = manager(tmp());
            m.registerTeam(team("T1", "bird", TeamStatus.AVAILABLE, 3));
            for (int k = 0; k < 10; k++) m.reportIncident("A", "1", "bird", "Owl", "injured", "Park", 1, false, List.of());
            ExecutorService pool = Executors.newFixedThreadPool(5);
            List<Future<Boolean>> fs = new ArrayList<>();
            for (int k = 1; k <= 10; k++) {
                final String id = String.format("INC-%04d", k);
                fs.add(pool.submit(() -> { try { m.assignTeam(id, "T1"); return true; } catch (TeamUnavailableException e) { return false; } }));
            }
            int ok = 0;
            for (Future<Boolean> f : fs) if (f.get()) ok++;
            pool.shutdown();
            check(ok == 3, "assigned " + ok);
            check(m.findTeam("T1").getCurrentIncidents() == 3, "workload");
        });

        System.out.println("\n" + passed + " passed, " + failed + " failed (total " + (passed + failed) + ")");
        System.exit(failed == 0 ? 0 : 1);
    }
}
