package org.acme.foodbeveragescheduling.domain;

import java.util.Objects;
import java.util.Set;

import ai.timefold.solver.core.api.domain.lookup.PlanningId;

public class Restaurant {
    @PlanningId
    private String id;
    private String name;
    private String location;
    
    private int maxCapacity;
    private RestaurantType type;
    private Set<String> specialtyServices;
    
    private double travelTimeFromMainLocation;
    private boolean requiresManagerOnSite;

    public Restaurant() {
    }

    public Restaurant(String id, String name, String location) {
        this.id = id;
        this.name = name;
        this.location = location;
    }

    public Restaurant(String id, String name, String location, RestaurantType type, 
                     Set<String> specialtyServices, boolean requiresManagerOnSite) {
        this.id = id;
        this.name = name;
        this.location = location;
        this.type = type;
        this.specialtyServices = specialtyServices;
        this.requiresManagerOnSite = requiresManagerOnSite;
    }

    public boolean hasSpecialtyService(String service) {
        return specialtyServices != null && specialtyServices.contains(service);
    }

    public boolean isHighVolumeLocation() {
        return type == RestaurantType.FINE_DINING || type == RestaurantType.SPORTS_BAR;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    public void setMaxCapacity(int maxCapacity) {
        this.maxCapacity = maxCapacity;
    }

    public RestaurantType getType() {
        return type;
    }

    public void setType(RestaurantType type) {
        this.type = type;
    }

    public Set<String> getSpecialtyServices() {
        return specialtyServices;
    }

    public void setSpecialtyServices(Set<String> specialtyServices) {
        this.specialtyServices = specialtyServices;
    }

    public double getTravelTimeFromMainLocation() {
        return travelTimeFromMainLocation;
    }

    public void setTravelTimeFromMainLocation(double travelTimeFromMainLocation) {
        this.travelTimeFromMainLocation = travelTimeFromMainLocation;
    }

    public boolean isRequiresManagerOnSite() {
        return requiresManagerOnSite;
    }

    public void setRequiresManagerOnSite(boolean requiresManagerOnSite) {
        this.requiresManagerOnSite = requiresManagerOnSite;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Restaurant restaurant)) return false;
        return Objects.equals(id, restaurant.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name + " (" + location + ")";
    }

    public enum RestaurantType {
        FAST_CASUAL,
        FINE_DINING,
        SPORTS_BAR,
        COFFEE_SHOP,
        CATERING
    }
}