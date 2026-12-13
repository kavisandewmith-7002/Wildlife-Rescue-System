# Urban Wildlife Rescue Coordination System (CM2601)

Java console application that records wildlife incidents, scores their priority,
matches rescue teams and saves everything to CSV files.

## Run (IntelliJ)
Open the project, right-click `src/Main.java` -> Run. Run tests: right-click `src/tests/TestRunner.java` -> Run.
## Run (command line)
`./run.sh` (Linux/Mac) or `run.bat` (Windows). Tests: `java -cp out tests.TestRunner`

## Structure
- `model/` entities and enums (Person, Animal, RescueIncident, RescueTeam ...)
- `exception/` custom checked exceptions
- `service/` PriorityCalculator, TeamMatcher, IncidentManager, IncidentProcessor (threads)
- `storage/` FileManager (CSV)  - `util/` AppLogger, SampleData  - `ui/` ConsoleApp  - `tests/` TestRunner
- `data/` CSV files (created on first run)  - `logs/app.log` log file (created at run time)

## Priority score
condition (injured 40, trapped 30, abandoned 20, displaced 10) + 30 immediate danger + 4 per animal (max 5)
+ 10 hazardous location + 2 x animal risk (bird 1, reptile 2, mammal 3), capped at 100.
CRITICAL >= 80, HIGH >= 60, MEDIUM >= 35, else LOW.
