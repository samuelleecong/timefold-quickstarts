package org.acme.foodbeveragescheduling.rest;

import java.time.Duration;

import jakarta.inject.Inject;

import ai.timefold.solver.core.api.solver.SolverManager;
import ai.timefold.solver.core.api.solver.SolverStatus;

import org.acme.foodbeveragescheduling.domain.FoodBeverageSchedule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
public class FoodBeverageSchedulingResourceIT {

    @Inject
    SolverManager<FoodBeverageSchedule, String> solverManager;

    @Inject
    DemoDataGenerator demoDataGenerator;

    @Test
    @Timeout(600_000) // 10 minutes
    public void solveDemoDataUntilFeasible() throws InterruptedException {
        FoodBeverageSchedule problem = demoDataGenerator.generateDemoData(DemoDataGenerator.DemoSize.SMALL);
        
        String jobId = given()
                .when()
                .contentType(ContentType.JSON)
                .body(problem)
                .post("/schedules/solve")
                .then()
                .statusCode(200)
                .extract()
                .asString();

        await()
                .atMost(Duration.ofMinutes(5))
                .pollInterval(Duration.ofMillis(500L))
                .until(() -> getSolution(jobId).getScore().isFeasible());

        // Verify the solution is feasible (no hard constraint violations)
        FoodBeverageSchedule solution = getSolution(jobId);
        assertNotNull(solution);
        assertNotNull(solution.getScore());
        assertTrue(solution.getScore().isFeasible(), 
                "Solution should be feasible but has score: " + solution.getScore());
        
        // Verify basic solution structure
        assertNotNull(solution.getEmployees());
        assertNotNull(solution.getShifts());
        assertFalse(solution.getEmployees().isEmpty());
        assertFalse(solution.getShifts().isEmpty());
        
        // Verify shifts have assignments
        long assignedShifts = solution.getShifts().stream()
                .filter(shift -> shift.getAssignedEmployees() != null && !shift.getAssignedEmployees().isEmpty())
                .count();
        assertTrue(assignedShifts > 0, "At least some shifts should be assigned");
    }

    @Test
    public void solveWithInvalidScheduleId() {
        given()
                .when()
                .get("/schedules/invalid-id")
                .then()
                .statusCode(500);
    }

    @Test
    public void generateAndRetrieveDemoData() {
        given()
                .when()
                .get("/demo-data?size=SMALL")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("employees", hasSize(greaterThan(0)))
                .body("shifts", hasSize(greaterThan(0)))
                .body("restaurants", hasSize(greaterThan(0)));
    }

    @Test
    public void generateDemoDataWithDifferentSizes() {
        // Test small size (updated based on DemoSize.SMALL)
        given()
                .when()
                .get("/demo-data/small")
                .then()
                .statusCode(200)
                .body("employees", hasSize(10))
                .body("restaurants", hasSize(1));

        // Test normal size (updated employee count)
        given()
                .when()
                .get("/demo-data/normal")
                .then()
                .statusCode(200)
                .body("employees", hasSize(95))
                .body("restaurants", hasSize(5));

        // Test large size
        given()
                .when()
                .get("/demo-data/large")
                .then()
                .statusCode(200)
                .body("employees", hasSize(25))
                .body("restaurants", hasSize(8));
    }

    @Test
    public void testConstraintAnalysis() {
        FoodBeverageSchedule problem = demoDataGenerator.generateDemoData(DemoDataGenerator.DemoSize.SMALL);
        
        String jobId = given()
                .when()
                .contentType(ContentType.JSON)
                .body(problem)
                .post("/schedules/solve")
                .then()
                .statusCode(200)
                .extract()
                .asString();

        // Wait a bit for some solving to happen
        await()
                .atMost(Duration.ofSeconds(10))
                .pollDelay(Duration.ofSeconds(2))
                .until(() -> getSolution(jobId).getScore() != null);

        // Test score analysis
        given()
                .when()
                .get("/schedules/analyze/" + jobId)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("score", notNullValue())
                .body("constraintAnalyses", notNullValue());
    }

    @Test
    public void testSolverStatusAndStopping() {
        FoodBeverageSchedule problem = demoDataGenerator.generateDemoData(DemoDataGenerator.DemoSize.SMALL);
        
        String jobId = given()
                .when()
                .contentType(ContentType.JSON)
                .body(problem)
                .post("/schedules/solve")
                .then()
                .statusCode(200)
                .extract()
                .asString();

        // Check status
        await()
                .atMost(Duration.ofSeconds(5))
                .until(() -> {
                    String status = given()
                            .when()
                            .get("/schedules/status/" + jobId)
                            .then()
                            .statusCode(200)
                            .extract()
                            .asString();
                    return "SOLVING_ACTIVE".equals(status);
                });

        // Stop solving
        given()
                .when()
                .delete("/schedules/solve/" + jobId)
                .then()
                .statusCode(200);

        // Verify it stopped
        await()
                .atMost(Duration.ofSeconds(5))
                .until(() -> {
                    SolverStatus status = getSolution(jobId).getSolverStatus();
                    return status == SolverStatus.NOT_SOLVING;
                });
    }

    private FoodBeverageSchedule getSolution(String jobId) {
        return RestAssured.given()
                .when()
                .get("/schedules/" + jobId)
                .then()
                .statusCode(200)
                .extract()
                .as(FoodBeverageSchedule.class);
    }
}