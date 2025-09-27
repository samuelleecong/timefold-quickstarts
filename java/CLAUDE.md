# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Repository Overview

This is the Timefold Solver Quickstarts repository for Java, containing multiple independent optimization examples using the Timefold Solver AI constraint solver. Each directory represents a standalone quickstart example demonstrating different optimization use cases like school timetabling, vehicle routing, employee scheduling, etc.

## Key Commands

### Build and Run (Maven)
- **Development mode**: `mvn quarkus:dev` (for Quarkus-based examples)
- **Build**: `mvn package` or `mvn clean package`
- **Run packaged**: `java -jar target/quarkus-app/quarkus-run.jar`
- **Test**: `mvn test`
- **Integration tests**: `mvn verify`

### Build and Run (Gradle) 
- **Development mode**: `gradle quarkusDev` (for Quarkus examples)
- **Build**: `gradle clean build`
- **Run packaged**: `java -jar build/quarkus-app/quarkus-run.jar`
- **Test**: `gradle test`
- **Run hello-world**: `gradle run` (for hello-world example)

### Enterprise Edition
- **Run with Enterprise**: `mvn clean quarkus:dev -Denterprise`
- **Package with Enterprise**: `mvn package -Denterprise`

### Native and Container
- **Native build**: `mvn package -Dnative`
- **Container build**: `mvn package -Dcontainer`
- **Run container**: `docker run -p 8080:8080 --rm $USER/[app-name]:1.0-SNAPSHOT`

### Single Test Execution
- **Maven**: `mvn test -Dtest=ClassName#methodName`
- **Gradle**: `gradle test --tests ClassName.methodName`

## Architecture

### Multi-Module Structure
The repository is organized as a Maven multi-module project with individual quickstarts as independent modules. Each quickstart follows the same architectural patterns but solves different optimization problems.

### Timefold Solver Framework Components

**Core Domain Pattern:**
- `@PlanningSolution` - Main solution class containing problem facts and planning entities
- `@PlanningEntity` - Classes with variables to be optimized (e.g., Lesson assignments)
- `@PlanningVariable` - Fields that the solver can change during optimization
- `@ProblemFactCollectionProperty` - Immutable data used for constraints
- `@PlanningScore` - The score field representing solution quality

**Constraint System:**
- `ConstraintProvider` implementations define hard and soft constraints
- Uses Timefold's constraint streams API for rule definition
- Hard constraints must be satisfied; soft constraints are optimization goals
- Constraint streams support joins, filters, grouping, and scoring

**REST API Pattern:**
- `*Resource` classes expose REST endpoints for the solver
- `*DemoResource` classes provide demo data generation
- Standard endpoints: solve, stop, status, demo data

**Testing Framework:**
- Uses JUnit 5 with Quarkus Test framework (`@QuarkusTest`)
- `ConstraintVerifier` for unit testing constraint logic
- Integration tests verify complete solve cycles
- Environment tests check solver configuration

### Project Structure Pattern (per quickstart)
```
src/main/java/org/acme/[domain]/
├── domain/           # Problem domain classes
│   ├── [Entity].java        # @PlanningEntity classes
│   └── [Solution].java      # @PlanningSolution class
├── rest/             # REST API endpoints
│   ├── [App]Resource.java       # Main solver endpoints
│   ├── [App]DemoResource.java   # Demo data endpoints
│   └── DemoDataGenerator.java   # Test data creation
└── solver/           # Constraint definitions
    └── [App]ConstraintProvider.java
```

### Common Patterns Across Examples

**Planning Variables:**
- Simple assignment (Room, Timeslot to Lesson)
- Chained variables (Vehicle routing sequences)
- List variables (Task assignments to employees)
- Shadow variables (calculated values dependent on planning variables)

**Constraint Types:**
- Resource conflicts (same resource, same time)
- Capacity constraints (not exceeding limits)
- Precedence constraints (ordering requirements)
- Load balancing (even distribution)
- Preference optimization (soft constraints)

**Configuration:**
- `application.properties` contains Timefold solver settings
- Termination conditions (time limit, score target)
- Logging levels for solver debugging
- Enterprise edition features (multi-threading)

## Working with Individual Quickstarts

Each quickstart is self-contained with its own pom.xml/build.gradle. When working on a specific example:

1. Navigate to the specific quickstart directory (e.g., `cd school-timetabling`)
2. Use the commands above within that directory
3. The web UI (when available) runs on http://localhost:8080
4. Check individual README.adoc files for example-specific details

## Solver Configuration Notes

- Default solver runs for 30 seconds (`quarkus.timefold.solver.termination.spent-limit=30s`)
- For debugging: enable `FULL_ASSERT` mode (reduces performance)
- For quick feasible solutions: set `best-score-limit=0hard/*soft`
- Enterprise edition enables multi-threading with `move-thread-count=AUTO`
- Native builds require specific Quarkus configuration for GraalVM