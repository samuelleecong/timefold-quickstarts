package org.acme.foodbeveragescheduling.domain;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import ai.timefold.solver.core.api.domain.lookup.PlanningId;

public class Employee {
    @PlanningId
    private String id;
    private String fullName;
    
    private Set<String> certifications;
    private Map<String, Integer> skillProficiency;
    private Set<LocalDateTime> unavailableSlots;
    private Restaurant preferredRestaurant;
    
    private double hourlyRate;
    private int maxHoursPerWeek;
    private boolean isPartTime;

    public Employee() {
    }

    public Employee(String id, String fullName) {
        this.id = id;
        this.fullName = fullName;
    }

    public Employee(String id, String fullName, Set<String> certifications, 
                   Map<String, Integer> skillProficiency, Set<LocalDateTime> unavailableSlots) {
        this.id = id;
        this.fullName = fullName;
        this.certifications = certifications;
        this.skillProficiency = skillProficiency;
        this.unavailableSlots = unavailableSlots;
    }

    public boolean hasCertification(String certification) {
        return certifications != null && certifications.contains(certification);
    }

    public boolean hasAllCertifications(Set<String> requiredCertifications) {
        return certifications != null && certifications.containsAll(requiredCertifications);
    }

    public int getSkillLevel(String skill) {
        return skillProficiency != null ? skillProficiency.getOrDefault(skill, 0) : 0;
    }

    public boolean isAvailableAt(LocalDateTime startTime, LocalDateTime endTime) {
        if (unavailableSlots == null) {
            return true;
        }
        return unavailableSlots.stream()
                .noneMatch(unavailable -> isTimeOverlapping(startTime, endTime, unavailable));
    }

    private boolean isTimeOverlapping(LocalDateTime startTime, LocalDateTime endTime, LocalDateTime unavailableTime) {
        return !startTime.isAfter(unavailableTime.plusHours(1)) && !endTime.isBefore(unavailableTime);
    }

    public boolean meetsMinimumSkillLevels(Map<String, Integer> minimumLevels) {
        if (minimumLevels == null || minimumLevels.isEmpty()) {
            return true;
        }
        return minimumLevels.entrySet().stream()
                .allMatch(entry -> getSkillLevel(entry.getKey()) >= entry.getValue());
    }

    public int getTotalSkillScore(Set<String> requiredCertifications) {
        if (requiredCertifications == null || skillProficiency == null) {
            return 0;
        }
        return requiredCertifications.stream()
                .mapToInt(this::getSkillLevel)
                .sum();
    }

    public int getTotalAssignedHours() {
        // This method will be used by constraints to calculate total hours from assigned shifts
        // The calculation should be done externally by the constraint streams
        // For now, this is a helper method that can be used with the constraint system
        return 0;
    }

    // ************************************************************************
    // Getters and setters
    // ************************************************************************

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Set<String> getCertifications() {
        return certifications;
    }

    public void setCertifications(Set<String> certifications) {
        this.certifications = certifications;
    }

    public Map<String, Integer> getSkillProficiency() {
        return skillProficiency;
    }

    public void setSkillProficiency(Map<String, Integer> skillProficiency) {
        this.skillProficiency = skillProficiency;
    }

    public Set<LocalDateTime> getUnavailableSlots() {
        return unavailableSlots;
    }

    public void setUnavailableSlots(Set<LocalDateTime> unavailableSlots) {
        this.unavailableSlots = unavailableSlots;
    }

    public Restaurant getPreferredRestaurant() {
        return preferredRestaurant;
    }

    public void setPreferredRestaurant(Restaurant preferredRestaurant) {
        this.preferredRestaurant = preferredRestaurant;
    }

    public double getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(double hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public int getMaxHoursPerWeek() {
        return maxHoursPerWeek;
    }

    public void setMaxHoursPerWeek(int maxHoursPerWeek) {
        this.maxHoursPerWeek = maxHoursPerWeek;
    }

    public boolean isPartTime() {
        return isPartTime;
    }

    public void setPartTime(boolean partTime) {
        isPartTime = partTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Employee employee)) return false;
        return Objects.equals(id, employee.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return fullName + " (" + id + ")";
    }
}