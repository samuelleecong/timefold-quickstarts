package org.acme.foodbeveragescheduling.solver;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.inject.Inject;

import ai.timefold.solver.test.api.score.stream.ConstraintVerifier;

import org.acme.foodbeveragescheduling.domain.Employee;
import org.acme.foodbeveragescheduling.domain.FoodBeverageSchedule;
import org.acme.foodbeveragescheduling.domain.Restaurant;
import org.acme.foodbeveragescheduling.domain.RestaurantShift;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class FoodBeverageSchedulingConstraintProviderTest {

    @Inject
    ConstraintVerifier<FoodBeverageSchedulingConstraintProviderSimple, FoodBeverageSchedule> constraintVerifier;

    // Test data
    private static final Restaurant RESTAURANT_1 = new Restaurant("R1", "Downtown Bistro", "Downtown");
    
    private static final Employee EMPLOYEE_1 = createEmployee("E1", "John Doe", 
            Set.of("Food Handler", "Manager"), Map.of("Food Handler", 4, "Customer Service", 5));
    private static final Employee EMPLOYEE_2 = createEmployee("E2", "Jane Smith", 
            Set.of("Food Handler", "Bartender"), Map.of("Food Handler", 3, "Bartender", 4));
    private static final Employee EMPLOYEE_3 = createEmployee("E3", "Bob Wilson", 
            Set.of("Cash Handling"), Map.of("Cash Handling", 3));

    private static final LocalDateTime MONDAY_9AM = LocalDateTime.of(2024, 1, 1, 9, 0);
    private static final LocalDateTime MONDAY_1PM = LocalDateTime.of(2024, 1, 1, 13, 0);

    @Test
    void exactStaffCount_correctStaffing_noViolation() {
        RestaurantShift shift = new RestaurantShift("S1", RESTAURANT_1, MONDAY_9AM, MONDAY_1PM, 2, Set.of("Food Handler"));
        shift.setAssignedEmployees(List.of(EMPLOYEE_1, EMPLOYEE_2));

        constraintVerifier.verifyThat(FoodBeverageSchedulingConstraintProviderSimple::exactStaffCount)
                .given(shift)
                .penalizesBy(0);
    }

    @Test
    void exactStaffCount_understaffed_penalized() {
        RestaurantShift shift = new RestaurantShift("S1", RESTAURANT_1, MONDAY_9AM, MONDAY_1PM, 3, Set.of("Food Handler"));
        shift.setAssignedEmployees(List.of(EMPLOYEE_1)); // Need 3, has 1

        constraintVerifier.verifyThat(FoodBeverageSchedulingConstraintProviderSimple::exactStaffCount)
                .given(shift)
                .penalizesBy(2); // |1 - 3| = 2
    }

    @Test
    void exactStaffCount_overstaffed_penalized() {
        RestaurantShift shift = new RestaurantShift("S1", RESTAURANT_1, MONDAY_9AM, MONDAY_1PM, 1, Set.of("Food Handler"));
        shift.setAssignedEmployees(List.of(EMPLOYEE_1, EMPLOYEE_2)); // Need 1, has 2

        constraintVerifier.verifyThat(FoodBeverageSchedulingConstraintProviderSimple::exactStaffCount)
                .given(shift)
                .penalizesBy(1); // |2 - 1| = 1
    }

    @Test
    void requiredCertifications_allCertificationsPresent_noViolation() {
        RestaurantShift shift = new RestaurantShift("S1", RESTAURANT_1, MONDAY_9AM, MONDAY_1PM, 2, 
                Set.of("Food Handler", "Manager"));
        shift.setAssignedEmployees(List.of(EMPLOYEE_1, EMPLOYEE_2)); // Both have Food Handler, E1 has Manager

        constraintVerifier.verifyThat(FoodBeverageSchedulingConstraintProviderSimple::requiredCertifications)
                .given(shift)
                .penalizesBy(0);
    }

    @Test
    void requiredCertifications_missingCertifications_penalized() {
        RestaurantShift shift = new RestaurantShift("S1", RESTAURANT_1, MONDAY_9AM, MONDAY_1PM, 2, 
                Set.of("Food Handler", "Manager", "Bartender"));
        shift.setAssignedEmployees(List.of(EMPLOYEE_1, EMPLOYEE_3)); // Missing Bartender certification

        constraintVerifier.verifyThat(FoodBeverageSchedulingConstraintProviderSimple::requiredCertifications)
                .given(shift)
                .penalizesBy(1); // 1 missing certification
    }

    @Test
    void managerRequiredWhenNeeded_managerPresent_noViolation() {
        RestaurantShift shift = new RestaurantShift("S1", RESTAURANT_1, MONDAY_9AM, MONDAY_1PM, 2, Set.of("Manager"));
        shift.setRequiresManagerPresent(true);
        shift.setAssignedEmployees(List.of(EMPLOYEE_1, EMPLOYEE_2)); // EMPLOYEE_1 has Manager certification

        constraintVerifier.verifyThat(FoodBeverageSchedulingConstraintProviderSimple::managerRequiredWhenNeeded)
                .given(shift)
                .penalizesBy(0);
    }

    @Test
    void managerRequiredWhenNeeded_noManager_penalized() {
        RestaurantShift shift = new RestaurantShift("S1", RESTAURANT_1, MONDAY_9AM, MONDAY_1PM, 2, Set.of());
        shift.setRequiresManagerPresent(true);
        shift.setAssignedEmployees(List.of(EMPLOYEE_2, EMPLOYEE_3)); // Neither has Manager certification

        constraintVerifier.verifyThat(FoodBeverageSchedulingConstraintProviderSimple::managerRequiredWhenNeeded)
                .given(shift)
                .penalizesBy(1);
    }

    @Test
    void maximizeSkillProficiency_higherSkills_rewarded() {
        RestaurantShift shift = new RestaurantShift("S1", RESTAURANT_1, MONDAY_9AM, MONDAY_1PM, 1, 
                Set.of("Food Handler", "Customer Service"));
        shift.setAssignedEmployees(List.of(EMPLOYEE_1)); // High skill employee

        constraintVerifier.verifyThat(FoodBeverageSchedulingConstraintProviderSimple::maximizeSkillProficiency)
                .given(shift)
                .rewardsWith(9); // Food Handler: 4 + Customer Service: 5 = 9
    }

    // Helper method to create employees with given properties
    private static Employee createEmployee(String id, String name, Set<String> certifications, Map<String, Integer> skillProficiency) {
        Employee employee = new Employee(id, name);
        employee.setCertifications(certifications);
        employee.setSkillProficiency(skillProficiency);
        employee.setMaxHoursPerWeek(40);
        return employee;
    }
}