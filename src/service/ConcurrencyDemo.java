package service;

import model.RescueIncident;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

// Demonstrates multi-threading by submitting reports and searching for teams concurrently
public class ConcurrencyDemo {
    private final IncidentManager manager;

    // Connects the demo to the main IncidentManager
    public ConcurrencyDemo(IncidentManager manager) { this.manager = manager; }

    // Runs a two-step concurrency test using thread pools
    public void run() throws InterruptedException {
        // Step 1: Submit 6 sample incident reports simultaneously using 4 threads
        ExecutorService pool = Executors.newFixedThreadPool(4);
        System.out.println("--- Step 1: 6 incident reports submitted at the same time ---");
        String[][] reports = {
            {"Demo A", "0711111111", "bird", "Pigeon", "injured", "Main Road", "1"},
            {"Demo B", "0722222222", "mammal", "Squirrel", "trapped", "Roof of school", "2"},
            {"Demo C", "0733333333", "reptile", "Monitor lizard", "displaced", "River bank", "1"},
            {"Demo D", "0744444444", "bird", "Heron", "abandoned", "Lake park", "4"},
            {"Demo E", "0755555555", "mammal", "Monkey", "injured", "Highway 5", "1"},
            {"Demo F", "0766666666", "reptile", "Cobra", "trapped", "Garden shed", "1"}};
        for (String[] r : reports) {
            pool.submit(() -> {
                try {
                    RescueIncident i = manager.reportIncident(r[0], r[1], r[2], r[3], r[4], r[5],
                            Integer.parseInt(r[6]), r[4].equals("injured"), List.of());
                    System.out.println("[" + Thread.currentThread().getName() + "] created " + i.getIncidentId()
                            + " priority " + i.getPriorityScore() + " " + i.getPriorityLevel());
                } catch (Exception e) {
                    System.out.println("[" + Thread.currentThread().getName() + "] error: " + e.getMessage());
                }
            });
        }
        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);

        // Step 2: Reassess priorities and find teams for all pending incidents in parallel
        System.out.println("--- Step 2: priorities + team search for every pending incident, in parallel ---");
        ExecutorService pool2 = Executors.newFixedThreadPool(4);
        for (RescueIncident i : manager.getPendingIncidents()) pool2.submit(new IncidentProcessor(manager, i.getIncidentId()));
        pool2.shutdown();
        pool2.awaitTermination(30, TimeUnit.SECONDS);
        System.out.println("--- Demo finished ---");
    }
}
