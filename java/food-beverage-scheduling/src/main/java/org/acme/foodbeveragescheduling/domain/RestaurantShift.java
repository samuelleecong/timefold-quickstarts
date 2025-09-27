package org.acme.foodbeveragescheduling.domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import ai.timefold.solver.core.api.domain.entity.PlanningEntity;
import ai.timefold.solver.core.api.domain.lookup.PlanningId;
import ai.timefold.solver.core.api.domain.variable.PlanningListVariable;

import com.fasterxml.jackson.annotation.JsonIgnore;

@PlanningEntity
public class RestaurantShift {
    @PlanningId
    private String id;
    
    private Restaurant restaurant;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    
    private int requiredStaffCount;
    private Set<String> requiredCertifications;
    private Map<String, Integer> minimumSkillLevels;
    
    private ShiftType shiftType;
    private int expectedCustomerVolume;
    private boolean requiresManagerPresent;
    
    @PlanningListVariable(allowsUnassignedValues = true)
    private List<Employee> assignedEmployees;

    public RestaurantShift() {
        this.assignedEmployees = new ArrayList<>();
    }

    public RestaurantShift(String id, Restaurant restaurant, LocalDateTime startTime, LocalDateTime endTime,
                          int requiredStaffCount, Set<String> requiredCertifications) {
        this.id = id;
        this.restaurant = restaurant;
        this.startTime = startTime;
        this.endTime = endTime;
        this.requiredStaffCount = requiredStaffCount;
        this.requiredCertifications = requiredCertifications;
        this.assignedEmployees = new ArrayList<>();
    }

    public RestaurantShift(String id, Restaurant restaurant, LocalDateTime startTime, LocalDateTime endTime,
                          int requiredStaffCount, Set<String> requiredCertifications,
                          Map<String, Integer> minimumSkillLevels, ShiftType shiftType) {
        this(id, restaurant, startTime, endTime, requiredStaffCount, requiredCertifications);
        this.minimumSkillLevels = minimumSkillLevels;
        this.shiftType = shiftType;
    }

    // ************************************************************************
    // Business logic methods
    // ************************************************************************

    @JsonIgnore
    public boolean isFullyStaffed() {
        return assignedEmployees.size() == requiredStaffCount;
    }

    @JsonIgnore
    public boolean isOverStaffed() {
        return assignedEmployees.size() > requiredStaffCount;
    }

    @JsonIgnore
    public boolean isUnderStaffed() {
        return assignedEmployees.size() < requiredStaffCount;
    }

    @JsonIgnore
    public int getStaffingGap() {
        return Math.max(0, requiredStaffCount - assignedEmployees.size());
    }

    @JsonIgnore
    public int getOverStaffingCount() {
        return Math.max(0, assignedEmployees.size() - requiredStaffCount);
    }

    @JsonIgnore
    public boolean hasAllRequiredCertifications() {
        if (requiredCertifications == null || requiredCertifications.isEmpty()) {
            return true;
        }
        
        Set<String> availableCertifications = assignedEmployees.stream()
                .flatMap(emp -> emp.getCertifications().stream())
                .collect(java.util.stream.Collectors.toSet());
                
        return availableCertifications.containsAll(requiredCertifications);
    }

    @JsonIgnore
    public boolean hasManagerIfRequired() {
        if (!requiresManagerPresent) {
            return true;
        }
        return assignedEmployees.stream()
                .anyMatch(emp -> emp.hasCertification("Manager"));
    }

    @JsonIgnore
    public int getTotalSkillScore() {
        if (requiredCertifications == null) {
            return 0;
        }
        return assignedEmployees.stream()
                .mapToInt(emp -> emp.getTotalSkillScore(requiredCertifications))
                .sum();
    }

    @JsonIgnore
    public double getDurationInHours() {
        return ChronoUnit.MINUTES.between(startTime, endTime) / 60.0;
    }

    @JsonIgnore
    public boolean overlapsWithShift(RestaurantShift other) {
        return !this.endTime.isBefore(other.startTime) && !this.startTime.isAfter(other.endTime);
    }

    @JsonIgnore
    public boolean isWeekendShift() {
        return startTime.getDayOfWeek().getValue() >= 6; // Saturday or Sunday
    }

    @JsonIgnore
    public boolean isEveningShift() {
        return startTime.getHour() >= 17; // 5 PM or later
    }

    @JsonIgnore
    public int getMissingCertificationCount() {
        if (requiredCertifications == null || requiredCertifications.isEmpty()) {
            return 0;
        }
        
        Set<String> availableCertifications = assignedEmployees.stream()
                .flatMap(emp -> emp.getCertifications().stream())
                .collect(java.util.stream.Collectors.toSet());
                
        return (int) requiredCertifications.stream()
                .filter(cert -> !availableCertifications.contains(cert))
                .count();
    }

    @JsonIgnore
    public boolean isConsecutiveDay(RestaurantShift other) {
        if (other == null) return false;
        
        // Check if shifts are on consecutive days
        long daysBetween = ChronoUnit.DAYS.between(this.startTime.toLocalDate(), other.startTime.toLocalDate());
        return Math.abs(daysBetween) == 1;
    }

    @JsonIgnore
    public double getTravelTimeToRestaurant(Restaurant other) {
        if (other == null || this.restaurant == null) {
            return 0.0;
        }
        
        if (this.restaurant.equals(other)) {
            return 0.0; // No travel time to same restaurant
        }
        
        // Simple model: Use both restaurants' travel time from main location
        // This approximates restaurant-to-restaurant travel time
        double thisRestaurantDistance = this.restaurant.getTravelTimeFromMainLocation();
        double otherRestaurantDistance = other.getTravelTimeFromMainLocation();
        
        // Average travel time between restaurants (simplified triangulation)
        return Math.abs(thisRestaurantDistance - otherRestaurantDistance) + 
               Math.min(thisRestaurantDistance, otherRestaurantDistance) * 0.3;
    }

    @JsonIgnore
    public double getConsecutiveShiftTravelTime(RestaurantShift nextShift) {
        if (nextShift == null) {
            return 0.0;
        }
        
        // Check if shifts are truly consecutive (same day or consecutive days)
        if (!this.isConsecutiveShift(nextShift)) {
            return 0.0; // Not consecutive, no travel constraint
        }
        
        return this.getTravelTimeToRestaurant(nextShift.getRestaurant());
    }

    @JsonIgnore
    public boolean isConsecutiveShift(RestaurantShift other) {
        if (other == null) {
            return false;
        }
        
        // Check if this shift ends and the other starts on the same day
        if (this.startTime.toLocalDate().equals(other.startTime.toLocalDate())) {
            // Same day: check if other shift starts within 4 hours of this shift ending
            long minutesBetween = ChronoUnit.MINUTES.between(this.endTime, other.startTime);
            return minutesBetween >= 0 && minutesBetween <= 240; // 0-4 hours gap
        }
        
        // Check if this shift ends late and other starts early next day
        if (this.endTime.toLocalDate().plusDays(1).equals(other.startTime.toLocalDate())) {
            // This shift ends late (after 10 PM) and next shift starts early next day (before 10 AM)
            return this.endTime.getHour() >= 22 && other.startTime.getHour() <= 10;
        }
        
        return false;
    }

    @JsonIgnore
    public boolean hasImpossibleTravelTime(RestaurantShift nextShift) {
        if (nextShift == null || !this.isConsecutiveShift(nextShift)) {
            return false;
        }
        
        double travelTimeMinutes = this.getConsecutiveShiftTravelTime(nextShift);
        long availableBreakMinutes = ChronoUnit.MINUTES.between(this.endTime, nextShift.startTime);
        
        // Impossible if travel time exceeds available break time
        return travelTimeMinutes > availableBreakMinutes;
    }

    @JsonIgnore  
    public double getTravelTimeFromEmployeeBase(Employee employee) {
        if (employee == null || employee.getPreferredRestaurant() == null) {
            // No preferred restaurant means no specific travel time
            return this.restaurant.getTravelTimeFromMainLocation();
        }
        
        // Use preferred restaurant as employee's "home base" for travel calculation
        return this.getTravelTimeToRestaurant(employee.getPreferredRestaurant());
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

    public Restaurant getRestaurant() {
        return restaurant;
    }

    public void setRestaurant(Restaurant restaurant) {
        this.restaurant = restaurant;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public int getRequiredStaffCount() {
        return requiredStaffCount;
    }

    public void setRequiredStaffCount(int requiredStaffCount) {
        this.requiredStaffCount = requiredStaffCount;
    }

    public Set<String> getRequiredCertifications() {
        return requiredCertifications;
    }

    public void setRequiredCertifications(Set<String> requiredCertifications) {
        this.requiredCertifications = requiredCertifications;
    }

    public Map<String, Integer> getMinimumSkillLevels() {
        return minimumSkillLevels;
    }

    public void setMinimumSkillLevels(Map<String, Integer> minimumSkillLevels) {
        this.minimumSkillLevels = minimumSkillLevels;
    }

    public ShiftType getShiftType() {
        return shiftType;
    }

    public void setShiftType(ShiftType shiftType) {
        this.shiftType = shiftType;
    }

    public int getExpectedCustomerVolume() {
        return expectedCustomerVolume;
    }

    public void setExpectedCustomerVolume(int expectedCustomerVolume) {
        this.expectedCustomerVolume = expectedCustomerVolume;
    }

    public boolean isRequiresManagerPresent() {
        return requiresManagerPresent;
    }

    public void setRequiresManagerPresent(boolean requiresManagerPresent) {
        this.requiresManagerPresent = requiresManagerPresent;
    }

    public List<Employee> getAssignedEmployees() {
        return assignedEmployees;
    }

    public void setAssignedEmployees(List<Employee> assignedEmployees) {
        this.assignedEmployees = assignedEmployees;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RestaurantShift that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return restaurant.getName() + " " + startTime + "-" + endTime + " (" + assignedEmployees.size() + "/" + requiredStaffCount + ")";
    }

    public enum ShiftType {
        BREAKFAST,
        LUNCH,
        DINNER,
        LATE_NIGHT,
        CATERING_EVENT,
        SPECIAL_EVENT
    }
}