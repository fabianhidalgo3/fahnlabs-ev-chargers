package com.emob.chargers.api.v1.session;

import com.emob.chargers.api.v1.ApiErrorExamples;
import com.emob.chargers.api.v1.PageResponse;
import com.emob.chargers.application.session.ChargingSessionService;
import com.emob.chargers.domain.shared.PageQuery;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Charging sessions", description = "Start, completion and history of charging sessions (ADMIN or OPERATOR)")
@ApiResponse(responseCode = "401", description = "Missing or invalid token",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                examples = @ExampleObject(value = ApiErrorExamples.UNAUTHORIZED)))
public class SessionController {

    private final ChargingSessionService service;

    public SessionController(ChargingSessionService service) {
        this.service = service;
    }

    @PostMapping("/chargers/{chargerId}/sessions")
    @Operation(summary = "Start a charging session",
            description = "Starts a session on an AVAILABLE charger. The charger switches to CHARGING until the session is completed. "
                    + "No request body.")
    @ApiResponse(responseCode = "201", description = "Session started")
    @ApiResponse(responseCode = "404", description = "The charger does not exist or was decommissioned",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.NOT_FOUND)))
    @ApiResponse(responseCode = "409", description = "The charger is not available",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.NOT_AVAILABLE)))
    public ResponseEntity<SessionResponse> start(@Parameter(description = "Charger id") @PathVariable UUID chargerId) {
        SessionResponse session = SessionResponse.from(service.start(chargerId));
        var location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/sessions/{id}").buildAndExpand(session.id()).toUri();
        return ResponseEntity.created(location).body(session);
    }

    @GetMapping("/chargers/{chargerId}/sessions")
    @Operation(summary = "Session history of a charger",
            description = "Returns the charger's sessions paginated, from the most recent to the oldest.")
    @ApiResponse(responseCode = "200", description = "Page of sessions")
    @ApiResponse(responseCode = "400", description = "Invalid pagination parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = """
                            {"title": "Validation failed", "status": 400, "detail": "The request has 1 invalid field(s)",
                             "errors": [{"field": "size", "message": "must be <= 100"}]}""")))
    @ApiResponse(responseCode = "404", description = "The charger does not exist or was decommissioned",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.NOT_FOUND)))
    public PageResponse<SessionResponse> history(
            @PathVariable UUID chargerId,
            @Parameter(description = "Page number (zero-based)", example = "0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "must be >= 0") int page,
            @Parameter(description = "Page size (1-100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "must be >= 1")
            @Max(value = PageQuery.MAX_SIZE, message = "must be <= 100") int size) {
        return PageResponse.from(service.history(chargerId, new PageQuery(page, size)), SessionResponse::from);
    }

    @GetMapping("/sessions/{id}")
    @Operation(summary = "Get a charging session", description = "Returns the details of a session.")
    @ApiResponse(responseCode = "200", description = "Session found")
    @ApiResponse(responseCode = "404", description = "The session does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public SessionResponse get(@PathVariable UUID id) {
        return SessionResponse.from(service.get(id));
    }

    @PostMapping("/sessions/{id}/complete")
    @Operation(summary = "Complete a charging session",
            description = "Records the delivered energy (kWh), computes the duration and sets the charger back to AVAILABLE.")
    @ApiResponse(responseCode = "200", description = "Session completed")
    @ApiResponse(responseCode = "400", description = "Missing or invalid energy",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = """
                            {"title": "Validation failed", "status": 400, "detail": "The request has 1 invalid field(s)",
                             "errors": [{"field": "energyKwh", "message": "must be >= 0"}]}""")))
    @ApiResponse(responseCode = "404", description = "The session does not exist",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The session was already completed",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.SESSION_COMPLETED)))
    public SessionResponse complete(@PathVariable UUID id, @Valid @RequestBody CompleteSessionRequest request) {
        return SessionResponse.from(service.complete(id, request.energyKwh()));
    }
}
