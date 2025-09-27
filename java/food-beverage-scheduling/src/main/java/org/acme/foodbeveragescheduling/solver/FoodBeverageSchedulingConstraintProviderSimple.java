package org.acme.foodbeveragescheduling.solver;

import ai.timefold.solver.core.api.score.buildin.hardmediumsoftlong.HardMediumSoftLongScore;
import ai.timefold.solver.core.api.score.stream.Constraint;
import ai.timefold.solver.core.api.score.stream.ConstraintCollectors;
import ai.timefold.solver.core.api.score.stream.ConstraintFactory;
import ai.timefold.solver.core.api.score.stream.ConstraintProvider;
import ai.timefold.solver.core.api.score.stream.Joiners;

import org.acme.foodbeveragescheduling.domain.Employee;
import org.acme.foodbeveragescheduling.domain.RestaurantShift;

/**
 * Simplified constraint provider to get system working quickly.
 * Focuses on core constraints with simple, reliable implementations.
 */
public class FoodBeverageSchedulingConstraintProviderSimple implements ConstraintProvider {

    @Override
    public Constraint[] defineConstraints(ConstraintFactory constraintFactory) {
        return new Constraint[] {
                // Hard constraints - Must be satisfied
                exactStaffCount(constraintFactory),
                requiredCertifications(constraintFactory),
                managerRequiredWhenNeeded(constraintFactory),
                employeeAvailability(constraintFactory),
                noDoubleBooking(constraintFactory),
                minimumSkillLevels(constraintFactory),
                impossibleTravelTime(constraintFactory),
                
                // Medium constraints - Important but not critical
                employeeMaxHoursPerWeek(constraintFactory),
                excessiveDailyTravel(constraintFactory),
                
                // Soft constraints - Optimization goals  
                maximizeSkillProficiency(constraintFactory),
                preferredRestaurantAssignment(constraintFactory),
                balanceWorkloadAcrossEmployees(constraintFactory),
                minimizeConsecutiveWorkDays(constraintFactory),
                minimizeTravelTime(constraintFactory)
        };
    }

    // ************************************************************************
    // Hard constraints
    // ************************************************************************

    Constraint exactStaffCount(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .filter(shift -> shift.getAssignedEmployees().size() != shift.getRequiredStaffCount())
                .penalize(HardMediumSoftLongScore.ONE_HARD, shift -> {
                    int assigned = shift.getAssignedEmployees().size();
                    int required = shift.getRequiredStaffCount();
                    if (assigned < required) {
                        // Understaffing is more critical - penalize heavily
                        return (required - assigned) * 10;
                    } else {
                        // Overstaffing is less critical - lighter penalty  
                        return (assigned - required) * 3;
                    }
                })
                .asConstraint("Exact staff count required");
    }

    Constraint requiredCertifications(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .filter(shift -> !shift.hasAllRequiredCertifications())
                .penalize(HardMediumSoftLongScore.ONE_HARD, RestaurantShift::getMissingCertificationCount)
                .asConstraint("Required certifications must be covered");
    }

    Constraint managerRequiredWhenNeeded(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .filter(shift -> shift.isRequiresManagerPresent() && !shift.hasManagerIfRequired())
                .penalize(HardMediumSoftLongScore.ONE_HARD)
                .asConstraint("Manager must be present when required");
    }

    Constraint employeeAvailability(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .filter(shift -> shift.getAssignedEmployees().stream()
                        .anyMatch(emp -> !emp.isAvailableAt(shift.getStartTime(), shift.getEndTime())))
                .penalize(HardMediumSoftLongScore.ONE_HARD)
                .asConstraint("Employee must be available for assigned shift");
    }

    Constraint noDoubleBooking(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .join(RestaurantShift.class, Joiners.filtering((shift1, shift2) -> 
                        !shift1.getId().equals(shift2.getId()) && 
                        shift1.overlapsWithShift(shift2)))
                .filter((shift1, shift2) -> shift1.getAssignedEmployees().stream()
                        .anyMatch(emp -> shift2.getAssignedEmployees().contains(emp)))
                .penalize(HardMediumSoftLongScore.ONE_HARD)
                .asConstraint("Employee cannot be double-booked");
    }

    Constraint minimumSkillLevels(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .filter(shift -> shift.getMinimumSkillLevels() != null && !shift.getMinimumSkillLevels().isEmpty())
                .filter(shift -> shift.getAssignedEmployees().stream()
                        .anyMatch(emp -> !emp.meetsMinimumSkillLevels(shift.getMinimumSkillLevels())))
                .penalize(HardMediumSoftLongScore.ONE_HARD)
                .asConstraint("Employees must meet minimum skill level requirements");
    }

    // ************************************************************************
    // Medium constraints - Important but not critical
    // ************************************************************************

    Constraint employeeMaxHoursPerWeek(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .join(Employee.class, Joiners.filtering((shift, employee) -> 
                        shift.getAssignedEmployees().contains(employee)))
                .groupBy((shift, employee) -> employee, 
                        (shift, employee) -> shift.getDurationInHours())
                .filter((employee, totalHours) -> employee.getMaxHoursPerWeek() > 0 && 
                        totalHours > employee.getMaxHoursPerWeek())
                .penalize(HardMediumSoftLongScore.ONE_MEDIUM, (employee, totalHours) -> 
                        (int) Math.max(0, totalHours - employee.getMaxHoursPerWeek()))
                .asConstraint("Employee should not exceed maximum hours per week");
    }

    // ************************************************************************
    // Soft constraints - Optimization goals
    // ************************************************************************

    Constraint maximizeSkillProficiency(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .reward(HardMediumSoftLongScore.ONE_SOFT, RestaurantShift::getTotalSkillScore)
                .asConstraint("Maximize skill proficiency");
    }

    Constraint preferredRestaurantAssignment(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .filter(shift -> shift.getAssignedEmployees().stream()
                        .anyMatch(employee -> employee.getPreferredRestaurant() != null
                                && employee.getPreferredRestaurant().equals(shift.getRestaurant())))
                .reward(HardMediumSoftLongScore.ONE_SOFT, shift -> (int) shift.getAssignedEmployees().stream()
                        .filter(employee -> employee.getPreferredRestaurant() != null
                                && employee.getPreferredRestaurant().equals(shift.getRestaurant()))
                        .count() * 5)
                .asConstraint("Prefer assigning employees to their preferred restaurant");
    }

    Constraint balanceWorkloadAcrossEmployees(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .join(Employee.class, Joiners.filtering((shift, employee) -> 
                        shift.getAssignedEmployees().contains(employee)))
                .groupBy((shift, employee) -> employee, 
                        (shift, employee) -> shift.getDurationInHours())
                .penalize(HardMediumSoftLongScore.ONE_SOFT, (employee, totalHours) -> {
                    // Penalize deviation from target workload (20 hours per week)
                    double targetHours = 20.0;
                    return (int) Math.abs(totalHours - targetHours);
                })
                .asConstraint("Balance workload across employees");
    }

    Constraint minimizeConsecutiveWorkDays(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .join(RestaurantShift.class, Joiners.filtering((shift1, shift2) -> 
                        !shift1.getId().equals(shift2.getId()) && 
                        shift1.isConsecutiveDay(shift2)))
                .filter((shift1, shift2) -> shift1.getAssignedEmployees().stream()
                        .anyMatch(emp -> shift2.getAssignedEmployees().contains(emp)))
                .penalize(HardMediumSoftLongScore.ONE_SOFT, (shift1, shift2) -> (int) shift1.getAssignedEmployees().stream()
                        .filter(emp -> shift2.getAssignedEmployees().contains(emp))
                        .count())
                .asConstraint("Minimize consecutive work days for employee well-being");
    }

    // ************************************************************************
    // Travel Time Constraints
    // ************************************************************************

    Constraint impossibleTravelTime(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .join(RestaurantShift.class, Joiners.filtering((shift1, shift2) -> 
                        !shift1.getId().equals(shift2.getId()) && 
                        shift1.hasImpossibleTravelTime(shift2)))
                .filter((shift1, shift2) -> shift1.getAssignedEmployees().stream()
                        .anyMatch(emp -> shift2.getAssignedEmployees().contains(emp)))
                .penalize(HardMediumSoftLongScore.ONE_HARD, (shift1, shift2) -> (int) shift1.getAssignedEmployees().stream()
                        .filter(emp -> shift2.getAssignedEmployees().contains(emp))
                        .count() * 100) // Heavy penalty for impossible travel
                .asConstraint("Employee cannot travel between consecutive shifts in time");
    }

    Constraint excessiveDailyTravel(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .join(Employee.class, Joiners.filtering((shift, employee) -> 
                        shift.getAssignedEmployees().contains(employee)))
                .groupBy((shift, employee) -> employee,
                        (shift, employee) -> shift.getStartTime().toLocalDate(),
                        ConstraintCollectors.sum((shift, employee) -> (int) shift.getTravelTimeFromEmployeeBase(employee)))
                .filter((employee, date, dailyTravelTime) -> dailyTravelTime > 90) // Max 90 minutes daily travel
                .penalize(HardMediumSoftLongScore.ONE_MEDIUM, (employee, date, dailyTravelTime) -> 
                        Math.max(0, dailyTravelTime - 90))
                .asConstraint("Employee should not have excessive daily travel time");
    }

    Constraint minimizeTravelTime(ConstraintFactory constraintFactory) {
        return constraintFactory.forEach(RestaurantShift.class)
                .join(Employee.class, Joiners.filtering((shift, employee) -> 
                        shift.getAssignedEmployees().contains(employee)))
                .penalize(HardMediumSoftLongScore.ONE_SOFT, (shift, employee) -> {
                    // Penalize travel time from employee's base (preferred restaurant)
                    double travelTime = shift.getTravelTimeFromEmployeeBase(employee);
                    return (int) Math.round(travelTime); // 1 point per minute of travel
                })
                .asConstraint("Minimize total travel time for all employees");
    }
}