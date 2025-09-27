package org.acme.foodbeveragescheduling.domain;

import java.util.List;

import ai.timefold.solver.core.api.domain.solution.PlanningEntityCollectionProperty;
import ai.timefold.solver.core.api.domain.solution.PlanningScore;
import ai.timefold.solver.core.api.domain.solution.PlanningSolution;
import ai.timefold.solver.core.api.domain.solution.ProblemFactCollectionProperty;
import ai.timefold.solver.core.api.domain.valuerange.ValueRangeProvider;
import ai.timefold.solver.core.api.score.buildin.hardmediumsoftlong.HardMediumSoftLongScore;
import ai.timefold.solver.core.api.solver.SolverStatus;

import com.fasterxml.jackson.annotation.JsonIgnore;

@PlanningSolution
public class FoodBeverageSchedule {

    private String name;

    @ProblemFactCollectionProperty
    @ValueRangeProvider
    private List<Employee> employees;
    
    @ProblemFactCollectionProperty
    private List<Restaurant> restaurants;
    
    @PlanningEntityCollectionProperty
    private List<RestaurantShift> shifts;

    @PlanningScore
    private HardMediumSoftLongScore score;

    private SolverStatus solverStatus;

    public FoodBeverageSchedule() {
    }

    public FoodBeverageSchedule(String name, List<Employee> employees, List<Restaurant> restaurants, List<RestaurantShift> shifts) {
        this.name = name;
        this.employees = employees;
        this.restaurants = restaurants;
        this.shifts = shifts;
    }

    public FoodBeverageSchedule(String name, HardMediumSoftLongScore score, SolverStatus solverStatus) {
        this.name = name;
        this.score = score;
        this.solverStatus = solverStatus;
    }

    // ************************************************************************
    // Business logic methods
    // ************************************************************************

    @JsonIgnore
    public int getTotalUnassignedEmployees() {
        return employees.size() - (int) employees.stream()
                .filter(emp -> shifts.stream()
                        .anyMatch(shift -> shift.getAssignedEmployees().contains(emp)))
                .count();
    }

    @JsonIgnore
    public int getTotalUnderstaffedShifts() {
        return (int) shifts.stream()
                .filter(RestaurantShift::isUnderStaffed)
                .count();
    }

    @JsonIgnore
    public int getTotalOverstaffedShifts() {
        return (int) shifts.stream()
                .filter(RestaurantShift::isOverStaffed)
                .count();
    }

    @JsonIgnore
    public int getTotalMissingCertifications() {
        return shifts.stream()
                .mapToInt(RestaurantShift::getMissingCertificationCount)
                .sum();
    }

    @JsonIgnore
    public double getAverageSkillScore() {
        return shifts.stream()
                .mapToInt(RestaurantShift::getTotalSkillScore)
                .average()
                .orElse(0.0);
    }

    // ************************************************************************
    // Getters and setters
    // ************************************************************************

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Employee> getEmployees() {
        return employees;
    }

    public void setEmployees(List<Employee> employees) {
        this.employees = employees;
    }

    public List<Restaurant> getRestaurants() {
        return restaurants;
    }

    public void setRestaurants(List<Restaurant> restaurants) {
        this.restaurants = restaurants;
    }

    public List<RestaurantShift> getShifts() {
        return shifts;
    }

    public void setShifts(List<RestaurantShift> shifts) {
        this.shifts = shifts;
    }

    public HardMediumSoftLongScore getScore() {
        return score;
    }

    public void setScore(HardMediumSoftLongScore score) {
        this.score = score;
    }

    public SolverStatus getSolverStatus() {
        return solverStatus;
    }

    public void setSolverStatus(SolverStatus solverStatus) {
        this.solverStatus = solverStatus;
    }
}