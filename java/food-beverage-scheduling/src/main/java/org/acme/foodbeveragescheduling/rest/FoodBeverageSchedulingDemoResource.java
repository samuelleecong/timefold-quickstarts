package org.acme.foodbeveragescheduling.rest;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import org.acme.foodbeveragescheduling.domain.FoodBeverageSchedule;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/demo-data")
@Tag(name = "Demo Data", description = "Generate demo data for testing the food & beverage scheduling")
@Produces(MediaType.APPLICATION_JSON)
public class FoodBeverageSchedulingDemoResource {

    @Inject
    DemoDataGenerator demoDataGenerator;

    @GET
    @Operation(summary = "Generate demo data")
    @APIResponse(responseCode = "200", description = "Demo schedule generated",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FoodBeverageSchedule.class)))
    public FoodBeverageSchedule generateDemoData(
            @Parameter(description = "Size of the demo dataset", 
                      schema = @Schema(type = SchemaType.STRING, enumeration = {"SMALL", "NORMAL", "LARGE"}))
            @QueryParam("size") String size,
            @Parameter(description = "Random seed for reproducible data generation (optional)", 
                      schema = @Schema(type = SchemaType.INTEGER))
            @QueryParam("seed") Long seed) {
        
        DemoDataGenerator.DemoSize demoSize;
        try {
            demoSize = size != null ? DemoDataGenerator.DemoSize.valueOf(size.toUpperCase()) : DemoDataGenerator.DemoSize.NORMAL;
        } catch (IllegalArgumentException e) {
            demoSize = DemoDataGenerator.DemoSize.NORMAL;
        }
        
        DemoDataGenerator generator = seed != null ? new DemoDataGenerator(seed) : demoDataGenerator;
        return generator.generateDemoData(demoSize);
    }

    @GET
    @Path("/small")
    @Operation(summary = "Generate small demo data (3 restaurants, 8 employees)")
    @APIResponse(responseCode = "200", description = "Small demo schedule generated")
    public FoodBeverageSchedule generateSmallDemoData() {
        return demoDataGenerator.generateDemoData(DemoDataGenerator.DemoSize.SMALL);
    }

    @GET
    @Path("/normal")
    @Operation(summary = "Generate normal demo data (5 restaurants, 15 employees)")
    @APIResponse(responseCode = "200", description = "Normal demo schedule generated")
    public FoodBeverageSchedule generateNormalDemoData() {
        return demoDataGenerator.generateDemoData(DemoDataGenerator.DemoSize.NORMAL);
    }

    @GET
    @Path("/large")
    @Operation(summary = "Generate large demo data (8 restaurants, 25 employees)")
    @APIResponse(responseCode = "200", description = "Large demo schedule generated")
    public FoodBeverageSchedule generateLargeDemoData() {
        return demoDataGenerator.generateDemoData(DemoDataGenerator.DemoSize.LARGE);
    }

    @GET
    @Path("/with-seed")
    @Operation(summary = "Generate demo data with specific seed for reproducible testing")
    @APIResponse(responseCode = "200", description = "Demo schedule generated with specified seed")
    public FoodBeverageSchedule generateDemoDataWithSeed(
            @Parameter(description = "Size of the demo dataset", 
                      schema = @Schema(type = SchemaType.STRING, enumeration = {"SMALL", "NORMAL", "LARGE"}), required = false)
            @QueryParam("size") String size,
            @Parameter(description = "Random seed for reproducible data generation", 
                      schema = @Schema(type = SchemaType.INTEGER), required = true)
            @QueryParam("seed") long seed) {
        
        DemoDataGenerator.DemoSize demoSize;
        try {
            demoSize = size != null ? DemoDataGenerator.DemoSize.valueOf(size.toUpperCase()) : DemoDataGenerator.DemoSize.NORMAL;
        } catch (IllegalArgumentException e) {
            demoSize = DemoDataGenerator.DemoSize.NORMAL;
        }
        
        DemoDataGenerator generator = new DemoDataGenerator(seed);
        return generator.generateDemoData(demoSize);
    }
}