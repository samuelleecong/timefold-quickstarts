package org.acme.foodbeveragescheduling.rest;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import ai.timefold.solver.core.api.score.buildin.hardmediumsoftlong.HardMediumSoftLongScore;
import ai.timefold.solver.core.api.solver.SolverJob;
import ai.timefold.solver.core.api.solver.SolverManager;

import org.acme.foodbeveragescheduling.domain.FoodBeverageSchedule;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("/schedules")
@Tag(name = "Food & Beverage Scheduling", 
     description = "Assign employees to restaurant shifts based on skills, availability, and capacity constraints")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class FoodBeverageSchedulingResource { // Fixed compilation issues

    private static final Logger LOGGER = LoggerFactory.getLogger(FoodBeverageSchedulingResource.class);

    @Inject
    SolverManager<FoodBeverageSchedule, String> solverManager;

    private final ConcurrentMap<String, SolverJob<FoodBeverageSchedule, String>> jobIdToJob = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, FoodBeverageSchedule> scheduleIdToSchedule = new ConcurrentHashMap<>();

    @GET
    @Path("/{scheduleId}")
    @Operation(summary = "Get a schedule by ID")
    @APIResponse(responseCode = "200", description = "The schedule",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FoodBeverageSchedule.class)))
    @APIResponse(responseCode = "404", description = "No schedule found")
    public FoodBeverageSchedule getSchedule(@PathParam("scheduleId") String scheduleId) {
        FoodBeverageSchedule schedule = scheduleIdToSchedule.get(scheduleId);
        if (schedule == null) {
            throw new IllegalStateException("No schedule found with scheduleId (" + scheduleId + ").");
        }
        return schedule;
    }

    @POST
    @Path("/solve")
    @Operation(summary = "Submit a schedule to start solving")
    @APIResponse(responseCode = "200", description = "Solve started",
            content = @Content(mediaType = MediaType.TEXT_PLAIN, schema = @Schema(type = SchemaType.STRING)))
    public String solve(FoodBeverageSchedule schedule) {
        String scheduleId = UUID.randomUUID().toString();
        scheduleIdToSchedule.put(scheduleId, schedule);
        SolverJob<FoodBeverageSchedule, String> solverJob = solverManager.solveAndListen(scheduleId, 
                id -> scheduleIdToSchedule.get(scheduleId),
                bestSolution -> scheduleIdToSchedule.put(scheduleId, bestSolution));
        jobIdToJob.put(scheduleId, solverJob);
        return scheduleId;
    }

    @GET
    @Path("/solve/{scheduleId}")
    @Operation(summary = "Get the solving status and best solution")
    @APIResponse(responseCode = "200", description = "The best solution found so far",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FoodBeverageSchedule.class)))
    @APIResponse(responseCode = "404", description = "No schedule found")
    public FoodBeverageSchedule getSolution(@PathParam("scheduleId") String scheduleId) {
        return getSchedule(scheduleId);
    }

    @DELETE
    @Path("/solve/{scheduleId}")
    @Operation(summary = "Stop solving")
    @APIResponse(responseCode = "200", description = "Solving stopped",
            content = @Content(mediaType = MediaType.TEXT_PLAIN, schema = @Schema(type = SchemaType.STRING)))
    @APIResponse(responseCode = "404", description = "No schedule found")
    public String stopSolving(@PathParam("scheduleId") String scheduleId) {
        SolverJob<FoodBeverageSchedule, String> solverJob = jobIdToJob.remove(scheduleId);
        if (solverJob == null) {
            return "No solve job found with scheduleId (" + scheduleId + ").";
        }
        solverJob.terminateEarly();
        return "Solving stopped for scheduleId (" + scheduleId + ").";
    }

    @GET
    @Path("/analyze/{scheduleId}")
    @Operation(summary = "Analyze the schedule score")
    @APIResponse(responseCode = "200", description = "The score analysis",
            content = @Content(mediaType = MediaType.APPLICATION_JSON))
    @APIResponse(responseCode = "404", description = "No schedule found")
    public String analyze(@PathParam("scheduleId") String scheduleId) {
        FoodBeverageSchedule schedule = getSchedule(scheduleId);
        return "Score analysis for schedule " + scheduleId + ": " + schedule.getScore();
    }

    @PUT
    @Path("/{scheduleId}")
    @Operation(summary = "Update a schedule")
    @APIResponse(responseCode = "200", description = "The updated schedule",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = FoodBeverageSchedule.class)))
    public FoodBeverageSchedule updateSchedule(@PathParam("scheduleId") String scheduleId, 
                                              FoodBeverageSchedule schedule) {
        scheduleIdToSchedule.put(scheduleId, schedule);
        return schedule;
    }

    @DELETE
    @Path("/{scheduleId}")
    @Operation(summary = "Delete a schedule")
    @APIResponse(responseCode = "200", description = "Schedule deleted")
    public Response deleteSchedule(@PathParam("scheduleId") String scheduleId) {
        FoodBeverageSchedule removedSchedule = scheduleIdToSchedule.remove(scheduleId);
        SolverJob<FoodBeverageSchedule, String> removedJob = jobIdToJob.remove(scheduleId);
        if (removedJob != null) {
            removedJob.terminateEarly();
        }
        if (removedSchedule == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok().build();
    }

    @GET
    @Path("/status/{scheduleId}")
    @Operation(summary = "Get the solving status")
    @APIResponse(responseCode = "200", description = "The solving status")
    public Response getSolvingStatus(@PathParam("scheduleId") String scheduleId) {
        SolverJob<FoodBeverageSchedule, String> solverJob = jobIdToJob.get(scheduleId);
        if (solverJob == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("No solve job found with scheduleId (" + scheduleId + ").")
                    .build();
        }
        return Response.ok(solverJob.getSolverStatus()).build();
    }
}