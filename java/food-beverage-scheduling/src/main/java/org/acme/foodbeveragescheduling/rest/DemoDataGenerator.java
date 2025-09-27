package org.acme.foodbeveragescheduling.rest;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;

import org.acme.foodbeveragescheduling.domain.Employee;
import org.acme.foodbeveragescheduling.domain.FoodBeverageSchedule;
import org.acme.foodbeveragescheduling.domain.Restaurant;
import org.acme.foodbeveragescheduling.domain.RestaurantShift;

@ApplicationScoped
public class DemoDataGenerator {

    public static final String[] FIRST_NAMES = {
            "Alex", "Jordan", "Sam", "Riley", "Casey", "Morgan", "Avery", "Parker", "Quinn", "Blake",
            "Emma", "Liam", "Olivia", "Noah", "Ava", "Isabella", "Sophia", "Jackson", "Lucas", "Mia"
    };

    public static final String[] LAST_NAMES = {
            "Smith", "Johnson", "Williams", "Brown", "Jones", "Garcia", "Miller", "Davis", "Rodriguez", "Martinez",
            "Hernandez", "Lopez", "Gonzalez", "Wilson", "Anderson", "Thomas", "Taylor", "Moore", "Jackson", "Martin"
    };

    public static final String[] CERTIFICATIONS = {
            "Food Handler", "Bartender", "Manager", "Allergen Certified", "Cash Handling"
    };

    public static final String[] SKILL_AREAS = {
            "Food Handler", "Bartender", "Customer Service", "Kitchen Operations", "Cash Handling"
    };

    private final Random random;

    public DemoDataGenerator() {
        // Default seed for reproducible testing
        this.random = new Random(0);
    }

    public DemoDataGenerator(long seed) {
        // Configurable seed for different test scenarios
        this.random = new Random(seed);
    }

    public FoodBeverageSchedule generateDemoData() {
        return generateDemoData(DemoSize.NORMAL);
    }

    public FoodBeverageSchedule generateDemoData(DemoSize demoSize) {
        System.out.println("🎯 DEMO DATA GENERATION: Size = " + demoSize);
        
        List<Restaurant> restaurants = generateRestaurants(demoSize.restaurantCount);
        List<Employee> employees = generateEmployees(demoSize.employeeCount, restaurants);
        List<RestaurantShift> shifts;
        
        System.out.println("📊 Generated " + employees.size() + " employees, " + restaurants.size() + " restaurants");
        
        if (demoSize == DemoSize.SMALL) {
            System.out.println("🔸 Using SMALL path");
            shifts = generateSimpleShifts(restaurants, employees);
        } else if (demoSize == DemoSize.NORMAL) {
            System.out.println("🔸 Using NORMAL path - should trigger ultra-hard optimization");
            shifts = generateOptimizedShifts(restaurants, employees, demoSize.shiftsPerRestaurant);
        } else {
            System.out.println("🔸 Using LARGE path");
            shifts = generateShifts(restaurants, demoSize.shiftsPerRestaurant);
        }

        System.out.println("✅ Demo data complete: " + shifts.size() + " shifts");
        return new FoodBeverageSchedule("Demo Schedule", employees, restaurants, shifts);
    }

    private List<Restaurant> generateRestaurants(int count) {
        List<Restaurant> restaurants = new ArrayList<>();
        
        String[] restaurantNames = {
                "Downtown Bistro", "Seaside Grill", "Mountain View Cafe", "City Sports Bar", 
                "Garden Terrace", "Harbor Light Restaurant", "Sunset Diner", "The Coffee Corner"
        };
        
        // Define location clusters with realistic travel times from main location (city center)
        LocationCluster[] locationClusters = {
                new LocationCluster("Downtown", 5, 10),           // Close to main location
                new LocationCluster("Waterfront", 8, 15),         // Close to downtown
                new LocationCluster("Business District", 10, 18), // Moderate distance
                new LocationCluster("Uptown", 15, 25),           // Further out
                new LocationCluster("Mall District", 12, 22),     // Shopping area
                new LocationCluster("Residential Area", 18, 30),  // Suburban
                new LocationCluster("Tourist Quarter", 20, 35),   // Tourist area (traffic)
                new LocationCluster("Shopping Center", 25, 40)    // Furthest suburban
        };

        Restaurant.RestaurantType[] types = Restaurant.RestaurantType.values();
        
        for (int i = 0; i < Math.min(count, restaurantNames.length); i++) {
            LocationCluster cluster = locationClusters[i % locationClusters.length];
            
            Restaurant restaurant = new Restaurant(
                    "R" + (i + 1),
                    restaurantNames[i],
                    cluster.name
            );
            
            restaurant.setType(types[i % types.length]);
            restaurant.setMaxCapacity(50 + random.nextInt(100));
            restaurant.setRequiresManagerOnSite(random.nextBoolean());
            
            // Generate realistic travel time within cluster range
            double travelTime = cluster.minTravelTime + 
                    random.nextDouble() * (cluster.maxTravelTime - cluster.minTravelTime);
            restaurant.setTravelTimeFromMainLocation(travelTime);
            
            Set<String> specialtyServices = new HashSet<>();
            if (random.nextBoolean()) specialtyServices.add("Catering");
            if (random.nextBoolean()) specialtyServices.add("Private Events");
            if (random.nextBoolean()) specialtyServices.add("Late Night");
            restaurant.setSpecialtyServices(specialtyServices);
            
            restaurants.add(restaurant);
        }
        
        return restaurants;
    }

    private List<Employee> generateEmployees(int count, List<Restaurant> restaurants) {
        List<Employee> employees = new ArrayList<>();
        
        for (int i = 0; i < count; i++) {
            String firstName = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)];
            String lastName = LAST_NAMES[random.nextInt(LAST_NAMES.length)];
            String id = "E" + (i + 1);
            
            Employee employee = new Employee(id, firstName + " " + lastName);
            
            // Assign 1-5 certifications
            Set<String> certifications = new HashSet<>();
            int certCount = 1 + random.nextInt(5);
            while (certifications.size() < certCount) {
                certifications.add(CERTIFICATIONS[random.nextInt(CERTIFICATIONS.length)]);
            }
            employee.setCertifications(certifications);
            
            // Assign skill proficiency levels (1-5) for each skill area
            Map<String, Integer> skillProficiency = new HashMap<>();
            for (String skill : SKILL_AREAS) {
                if (certifications.contains(skill) || random.nextBoolean()) {
                    int proficiency = certifications.contains(skill) ? 
                            3 + random.nextInt(3) : // 3-5 if certified
                            1 + random.nextInt(3);   // 1-3 if not certified
                    skillProficiency.put(skill, proficiency);
                }
            }
            employee.setSkillProficiency(skillProficiency);
            
            // Set availability constraints
            Set<LocalDateTime> unavailableSlots = generateUnavailableSlots();
            employee.setUnavailableSlots(unavailableSlots);
            
            // Set employment details
            employee.setPartTime(random.nextBoolean());
            employee.setMaxHoursPerWeek(employee.isPartTime() ? 20 + random.nextInt(16) : 35 + random.nextInt(10));
            employee.setHourlyRate(12.0 + random.nextDouble() * 18.0); // $12-30/hour
            
            // Assign preferred restaurant for travel optimization
            // 80% of employees have a preferred restaurant (their "home base")
            if (random.nextDouble() < 0.8 && !restaurants.isEmpty()) {
                // Prefer restaurants with shorter travel times (simulates living closer)
                Restaurant preferredRestaurant = selectPreferredRestaurant(restaurants);
                employee.setPreferredRestaurant(preferredRestaurant);
            }
            
            employees.add(employee);
        }
        
        return employees;
    }

    private Restaurant selectPreferredRestaurant(List<Restaurant> restaurants) {
        // Weight selection toward restaurants with shorter travel times (closer to employee's "home")
        // This creates realistic clusters where employees prefer nearby restaurants
        
        // Calculate weights inversely proportional to travel time
        double[] weights = new double[restaurants.size()];
        double totalWeight = 0.0;
        
        for (int i = 0; i < restaurants.size(); i++) {
            Restaurant restaurant = restaurants.get(i);
            // Inverse weight: closer restaurants (lower travel time) get higher weight
            // Add 1 to avoid division by zero for restaurants at main location
            double weight = 1.0 / (restaurant.getTravelTimeFromMainLocation() + 1.0);
            weights[i] = weight;
            totalWeight += weight;
        }
        
        // Weighted random selection
        double randomValue = random.nextDouble() * totalWeight;
        double cumulativeWeight = 0.0;
        
        for (int i = 0; i < restaurants.size(); i++) {
            cumulativeWeight += weights[i];
            if (randomValue <= cumulativeWeight) {
                return restaurants.get(i);
            }
        }
        
        // Fallback (should never reach here)
        return restaurants.get(0);
    }

    private Set<LocalDateTime> generateUnavailableSlots() {
        Set<LocalDateTime> unavailableSlots = new HashSet<>();
        
        // Add some random unavailable periods
        LocalDateTime baseTime = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        
        // Add 0-3 unavailable time slots
        int unavailableCount = random.nextInt(4);
        for (int i = 0; i < unavailableCount; i++) {
            LocalDateTime unavailableTime = baseTime
                    .plusDays(random.nextInt(7))
                    .plusHours(8 + random.nextInt(12));
            unavailableSlots.add(unavailableTime);
        }
        
        return unavailableSlots;
    }

    private List<RestaurantShift> generateShifts(List<Restaurant> restaurants, int shiftsPerRestaurant) {
        List<RestaurantShift> shifts = new ArrayList<>();
        int shiftId = 1;
        
        for (Restaurant restaurant : restaurants) {
            for (int day = 0; day < 7; day++) {
                LocalDateTime baseDate = LocalDateTime.now()
                        .plusDays(day)
                        .withHour(0)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);
                
                // Generate shifts throughout the day
                List<RestaurantShift> dailyShifts = generateDailyShifts(restaurant, baseDate, shiftId);
                shifts.addAll(dailyShifts);
                shiftId += dailyShifts.size();
            }
        }
        
        return shifts;
    }

    private List<RestaurantShift> generateSimpleShifts(List<Restaurant> restaurants, List<Employee> employees) {
        List<RestaurantShift> shifts = new ArrayList<>();
        Restaurant restaurant = restaurants.get(0); // Use first restaurant
        LocalDateTime today = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        
        // Make all employees super qualified - give them all certifications
        Set<String> allCerts = Set.of("Food Handler", "Bartender", "Manager", "Allergen Certified", "Cash Handling");
        for (Employee emp : employees) {
            emp.setCertifications(allCerts);
        }
        
        // Create just 3 simple shifts that are definitely solvable
        // Shift 1: Morning shift - needs 2 people, only basic certs
        RestaurantShift shift1 = new RestaurantShift("SIMPLE-1", restaurant, 
                today.withHour(9), today.withHour(13), 
                2, Set.of("Food Handler"));
        shift1.setShiftType(RestaurantShift.ShiftType.LUNCH);
        shift1.setRequiresManagerPresent(false);
        shifts.add(shift1);
        
        // Shift 2: Afternoon shift - needs 1 person, basic certs  
        RestaurantShift shift2 = new RestaurantShift("SIMPLE-2", restaurant,
                today.withHour(14), today.withHour(18),
                1, Set.of("Food Handler"));
        shift2.setShiftType(RestaurantShift.ShiftType.DINNER);  
        shift2.setRequiresManagerPresent(false);
        shifts.add(shift2);
        
        // Shift 3: Evening shift - needs 2 people, includes manager
        RestaurantShift shift3 = new RestaurantShift("SIMPLE-3", restaurant,
                today.withHour(19), today.withHour(23),
                2, Set.of("Food Handler", "Manager"));
        shift3.setShiftType(RestaurantShift.ShiftType.DINNER);
        shift3.setRequiresManagerPresent(true);
        shifts.add(shift3);
        
        return shifts;
    }

    private List<RestaurantShift> generateOptimizedShifts(List<Restaurant> restaurants, List<Employee> employees, int shiftsPerRestaurant) {
        // Optimize employees for better solvability
        optimizeEmployeesForMedium(employees);
        
        // Generate normal shifts but with optimized employee pool
        return generateShifts(restaurants, shiftsPerRestaurant);
    }
    
    private void optimizeEmployeesForMedium(List<Employee> employees) {
        // CHALLENGING MODE: Balance constraints to make problem solvable but not trivial
        Set<String> allCerts = Set.of("Food Handler", "Bartender", "Manager", "Allergen Certified", "Cash Handling");
        
        System.out.println("🚀 CHALLENGING MODE: Optimizing " + employees.size() + " employees");
        
        for (Employee emp : employees) {
            // Debug: Check initial state
            int initialUnavailable = emp.getUnavailableSlots() != null ? emp.getUnavailableSlots().size() : 0;
            int initialCerts = emp.getCertifications() != null ? emp.getCertifications().size() : 0;
            
            // Strategic certification distribution: 80% get most certs, 20% are specialists
            if (random.nextDouble() < 0.8) {
                // 80% get 4-5 certifications (well qualified)
                Set<String> empCerts = new HashSet<>(emp.getCertifications());
                while (empCerts.size() < 4 + random.nextInt(2)) {
                    empCerts.add(CERTIFICATIONS[random.nextInt(CERTIFICATIONS.length)]);
                }
                emp.setCertifications(empCerts);
            } else {
                // 20% remain specialists with 2-3 certifications (creates interesting constraints)
                Set<String> empCerts = new HashSet<>();
                int certCount = 2 + random.nextInt(2);
                while (empCerts.size() < certCount) {
                    empCerts.add(CERTIFICATIONS[random.nextInt(CERTIFICATIONS.length)]);
                }
                emp.setCertifications(empCerts);
            }
            
            // Reduce availability constraints but don't eliminate: 70% reduction
            Set<LocalDateTime> reducedUnavailable = new HashSet<>();
            if (emp.getUnavailableSlots() != null) {
                List<LocalDateTime> originalSlots = new ArrayList<>(emp.getUnavailableSlots());
                int keepCount = (int) (originalSlots.size() * 0.3); // Keep 30% of unavailable slots
                for (int i = 0; i < keepCount; i++) {
                    reducedUnavailable.add(originalSlots.get(random.nextInt(originalSlots.size())));
                }
            }
            emp.setUnavailableSlots(reducedUnavailable);
            
            // Moderate skill boost: ensure competency but maintain variation
            Map<String, Integer> skillProficiency = new HashMap<>();
            for (String skill : SKILL_AREAS) {
                if (emp.getCertifications().contains(skill)) {
                    skillProficiency.put(skill, 3 + random.nextInt(3)); // 3-5 for certified skills
                } else {
                    skillProficiency.put(skill, 1 + random.nextInt(3)); // 1-3 for uncertified
                }
            }
            emp.setSkillProficiency(skillProficiency);
            
            // Debug: Verify changes
            System.out.println("📋 " + emp.getId() + ": certs " + initialCerts + "→" + emp.getCertifications().size() + 
                             ", unavailable " + initialUnavailable + "→" + emp.getUnavailableSlots().size());
        }
        
        System.out.println("✅ CHALLENGING optimization completed - problems remain solvable but not trivial");
    }

    private List<RestaurantShift> generateDailyShifts(Restaurant restaurant, LocalDateTime baseDate, int startingId) {
        List<RestaurantShift> shifts = new ArrayList<>();
        int shiftId = startingId;
        
        // FIXED: Non-overlapping shifts to eliminate capacity bottlenecks
        
        // Breakfast shift (7:00-10:30) - NO OVERLAP with lunch
        if (restaurant.getType() != Restaurant.RestaurantType.SPORTS_BAR) {
            shifts.add(createShift(String.valueOf(shiftId++), restaurant, 
                    baseDate.withHour(7), baseDate.withHour(10).withMinute(30),
                    1 + random.nextInt(2), // 1-2 people
                    RestaurantShift.ShiftType.BREAKFAST,
                    Set.of("Food Handler")));
        }
        
        // Lunch shift (11:30-16:30) - NO OVERLAP with breakfast or dinner
        shifts.add(createShift(String.valueOf(shiftId++), restaurant,
                baseDate.withHour(11).withMinute(30), baseDate.withHour(16).withMinute(30),
                2 + random.nextInt(2), // 2-3 people
                RestaurantShift.ShiftType.LUNCH,
                Set.of("Food Handler", "Cash Handling")));
        
        // Dinner shift (17:30-21:30) - NO OVERLAP with lunch or late night
        Set<String> dinnerCerts = new HashSet<>(Set.of("Food Handler", "Cash Handling"));
        if (restaurant.getType() == Restaurant.RestaurantType.FINE_DINING) {
            dinnerCerts.add("Manager");
        }
        if (restaurant.getType() == Restaurant.RestaurantType.SPORTS_BAR) {
            dinnerCerts.add("Bartender");
        }
        
        shifts.add(createShift(String.valueOf(shiftId++), restaurant,
                baseDate.withHour(17).withMinute(30), baseDate.withHour(21).withMinute(30),
                2 + random.nextInt(3), // 2-4 people  
                RestaurantShift.ShiftType.DINNER,
                dinnerCerts));
        
        // Late night shift (22:30-01:30) - NO OVERLAP with dinner
        if (restaurant.getType() == Restaurant.RestaurantType.SPORTS_BAR || 
            (restaurant.getSpecialtyServices() != null && restaurant.getSpecialtyServices().contains("Late Night"))) {
            shifts.add(createShift(String.valueOf(shiftId++), restaurant,
                    baseDate.withHour(22).withMinute(30), baseDate.plusDays(1).withHour(1).withMinute(30),
                    1 + random.nextInt(2), // 1-2 people
                    RestaurantShift.ShiftType.LATE_NIGHT,
                    Set.of("Food Handler", "Bartender")));
        }
        
        return shifts;
    }

    private RestaurantShift createShift(String id, Restaurant restaurant, LocalDateTime start, LocalDateTime end,
                                       int staffCount, RestaurantShift.ShiftType shiftType, Set<String> requiredCerts) {
        RestaurantShift shift = new RestaurantShift(id, restaurant, start, end, staffCount, requiredCerts);
        shift.setShiftType(shiftType);
        
        // Set minimum skill levels
        Map<String, Integer> minimumSkillLevels = new HashMap<>();
        if (restaurant.getType() == Restaurant.RestaurantType.FINE_DINING) {
            minimumSkillLevels.put("Customer Service", 4);
            minimumSkillLevels.put("Food Handler", 3);
        } else if (restaurant.isHighVolumeLocation()) {
            minimumSkillLevels.put("Customer Service", 3);
        }
        shift.setMinimumSkillLevels(minimumSkillLevels);
        
        // Set expected customer volume
        shift.setExpectedCustomerVolume(generateCustomerVolume(shiftType, restaurant.getType()));
        
        // Require manager for dinner shifts at fine dining or when restaurant requires it  
        // ULTRA-HARD FIX: Exclude breakfast from manager requirements to test theory
        shift.setRequiresManagerPresent(
                (shiftType == RestaurantShift.ShiftType.DINNER && restaurant.getType() == Restaurant.RestaurantType.FINE_DINING) ||
                (restaurant.isRequiresManagerOnSite() && shiftType != RestaurantShift.ShiftType.LATE_NIGHT && shiftType != RestaurantShift.ShiftType.BREAKFAST)
        );
        
        return shift;
    }

    private int generateCustomerVolume(RestaurantShift.ShiftType shiftType, Restaurant.RestaurantType restaurantType) {
        int baseVolume = switch (shiftType) {
            case BREAKFAST -> 20 + random.nextInt(30);
            case LUNCH -> 40 + random.nextInt(60);
            case DINNER -> 60 + random.nextInt(80);
            case LATE_NIGHT -> 10 + random.nextInt(20);
            default -> 30 + random.nextInt(40);
        };
        
        // Adjust for restaurant type
        double multiplier = switch (restaurantType) {
            case FINE_DINING -> 0.7; // Lower volume, higher quality
            case SPORTS_BAR -> 1.3; // Higher volume
            case FAST_CASUAL -> 1.5; // Highest volume
            default -> 1.0;
        };
        
        return (int) (baseVolume * multiplier);
    }

    /**
     * Location cluster for realistic travel time generation.
     * Groups restaurants by geographic proximity with realistic travel time ranges.
     */
    private static class LocationCluster {
        final String name;
        final double minTravelTime;
        final double maxTravelTime;

        LocationCluster(String name, double minTravelTime, double maxTravelTime) {
            this.name = name;
            this.minTravelTime = minTravelTime;
            this.maxTravelTime = maxTravelTime;
        }
    }

    public enum DemoSize {
        SMALL(1, 10, 1),
        NORMAL(5, 120, 3),  // SATURATION TEST: 120 employees for ~119 shifts (1.0x ratio)
        LARGE(8, 160, 4);  // SATURATION TEST: 160 employees for ~160 shifts (1.0x ratio)

        public final int restaurantCount;
        public final int employeeCount;
        public final int shiftsPerRestaurant;

        DemoSize(int restaurantCount, int employeeCount, int shiftsPerRestaurant) {
            this.restaurantCount = restaurantCount;
            this.employeeCount = employeeCount;
            this.shiftsPerRestaurant = shiftsPerRestaurant;
        }
    }
}