package org.acme.foodbeveragescheduling.solver;

import java.util.Objects;

import ai.timefold.solver.core.impl.heuristic.selector.common.nearby.NearbyDistanceMeter;

import org.acme.foodbeveragescheduling.domain.Employee;

/**
 * Custom distance meter for employee-to-employee proximity in scheduling optimization.
 * This helps the solver make intelligent nearby selections based on employee similarity,
 * improving performance and solution quality.
 */
public class EmployeeDistanceMeter implements NearbyDistanceMeter<Employee, Employee> {

    @Override
    public double getNearbyDistance(Employee origin, Employee destination) {
        if (Objects.equals(origin, destination)) {
            return 0.0;
        }

        double distance = 0.0;

        // Factor 1: Certification overlap (lower distance = more similar certifications)
        // Employees with similar certifications can often substitute for each other
        double certificationDistance = calculateCertificationDistance(origin, destination);
        distance += certificationDistance * 3.0; // Weight: 3.0

        // Factor 2: Skill proficiency similarity (lower distance = similar skill levels)
        // Employees with similar skill levels provide comparable service quality
        double skillDistance = calculateSkillDistance(origin, destination);
        distance += skillDistance * 2.0; // Weight: 2.0

        // Factor 3: Employment type similarity (part-time vs full-time)
        // Similar employment types often have similar availability patterns
        double employmentTypeDistance = calculateEmploymentTypeDistance(origin, destination);
        distance += employmentTypeDistance * 1.5; // Weight: 1.5

        // Factor 4: Preferred restaurant similarity
        // Employees preferring the same restaurant are more interchangeable
        double restaurantPreferenceDistance = calculateRestaurantPreferenceDistance(origin, destination);
        distance += restaurantPreferenceDistance * 1.0; // Weight: 1.0

        // Factor 5: Availability pattern similarity
        // Employees with similar unavailability patterns are more substitutable
        double availabilityDistance = calculateAvailabilityDistance(origin, destination);
        distance += availabilityDistance * 1.0; // Weight: 1.0

        return distance;
    }

    private double calculateCertificationDistance(Employee origin, Employee destination) {
        if (origin.getCertifications() == null || destination.getCertifications() == null) {
            return 1.0; // Maximum distance if either has no certifications
        }

        // Calculate Jaccard distance: 1 - (intersection / union)
        long intersection = origin.getCertifications().stream()
                .filter(cert -> destination.getCertifications().contains(cert))
                .count();

        long union = origin.getCertifications().size() + destination.getCertifications().size() - intersection;

        if (union == 0) {
            return 0.0; // Both have no certifications
        }

        return 1.0 - ((double) intersection / union);
    }

    private double calculateSkillDistance(Employee origin, Employee destination) {
        if (origin.getSkillProficiency() == null || destination.getSkillProficiency() == null) {
            return 1.0; // Maximum distance if either has no skills
        }

        // Calculate normalized Euclidean distance between skill vectors
        double sumSquaredDifferences = 0.0;
        int skillCount = 0;

        // Check all possible skills from both employees
        var allSkills = new java.util.HashSet<String>();
        allSkills.addAll(origin.getSkillProficiency().keySet());
        allSkills.addAll(destination.getSkillProficiency().keySet());

        for (String skill : allSkills) {
            int originLevel = origin.getSkillLevel(skill);
            int destinationLevel = destination.getSkillLevel(skill);
            
            double difference = originLevel - destinationLevel;
            sumSquaredDifferences += difference * difference;
            skillCount++;
        }

        if (skillCount == 0) {
            return 0.0; // No skills to compare
        }

        // Normalize by maximum possible distance (5-0)^2 = 25 per skill
        double maxPossibleDistance = skillCount * 25.0;
        return Math.sqrt(sumSquaredDifferences) / Math.sqrt(maxPossibleDistance);
    }

    private double calculateEmploymentTypeDistance(Employee origin, Employee destination) {
        // Simple binary distance: 0 if same type, 1 if different
        return origin.isPartTime() == destination.isPartTime() ? 0.0 : 1.0;
    }

    private double calculateRestaurantPreferenceDistance(Employee origin, Employee destination) {
        if (origin.getPreferredRestaurant() == null && destination.getPreferredRestaurant() == null) {
            return 0.0; // Both have no preference
        }
        
        if (origin.getPreferredRestaurant() == null || destination.getPreferredRestaurant() == null) {
            return 0.5; // One has preference, other doesn't
        }

        // Check if they prefer the same restaurant
        return Objects.equals(origin.getPreferredRestaurant(), destination.getPreferredRestaurant()) ? 0.0 : 1.0;
    }

    private double calculateAvailabilityDistance(Employee origin, Employee destination) {
        if (origin.getUnavailableSlots() == null && destination.getUnavailableSlots() == null) {
            return 0.0; // Both are fully available
        }

        if (origin.getUnavailableSlots() == null || destination.getUnavailableSlots() == null) {
            return 0.5; // One is fully available, other has constraints
        }

        // Calculate overlap in unavailable slots
        long intersection = origin.getUnavailableSlots().stream()
                .filter(slot -> destination.getUnavailableSlots().contains(slot))
                .count();

        long union = origin.getUnavailableSlots().size() + destination.getUnavailableSlots().size() - intersection;

        if (union == 0) {
            return 0.0; // Both have no unavailable slots
        }

        // Jaccard distance for availability patterns
        return 1.0 - ((double) intersection / union);
    }
}