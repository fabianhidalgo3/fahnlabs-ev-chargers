package com.emob.chargers.api.v1.charger;

import com.emob.chargers.api.v1.ApiErrorExamples;
import com.emob.chargers.api.v1.PageResponse;
import com.emob.chargers.application.charger.ChargerService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/chargers")
@Tag(name = "Chargers", description = "Charger catalog management. Create, update and decommission require the ADMIN role; queries: ADMIN or OPERATOR.")
@ApiResponse(responseCode = "401", description = "Missing or invalid token",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                examples = @ExampleObject(value = ApiErrorExamples.UNAUTHORIZED)))
public class ChargerController {

    private final ChargerService service;

    public ChargerController(ChargerService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Register a charger (ADMIN)",
            description = "Creates a charger with a unique code. If `status` is omitted it starts as AVAILABLE.")
    @ApiResponse(responseCode = "201", description = "Charger created; the Location header points to the resource")
    @ApiResponse(responseCode = "400", description = "Invalid data",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.VALIDATION)))
    @ApiResponse(responseCode = "403", description = "Role is not ADMIN",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.FORBIDDEN)))
    @ApiResponse(responseCode = "409", description = "Duplicate code",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.DUPLICATE_CODE)))
    public ResponseEntity<ChargerResponse> register(@Valid @RequestBody CreateChargerRequest request) {
        ChargerResponse created = ChargerResponse.from(service.register(request.toCommand()));
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "List active chargers",
            description = "Returns a page of active (not decommissioned) chargers, sorted by code.")
    @ApiResponse(responseCode = "200", description = "Page of chargers")
    @ApiResponse(responseCode = "400", description = "Invalid pagination parameters",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<ChargerResponse> list(
            @Parameter(description = "Page number (zero-based)", example = "0")
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "must be >= 0") int page,
            @Parameter(description = "Page size (1-100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "must be >= 1")
            @Max(value = PageQuery.MAX_SIZE, message = "must be <= 100") int size) {
        return PageResponse.from(service.list(new PageQuery(page, size)), ChargerResponse::from);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a charger", description = "Returns the details of an active charger.")
    @ApiResponse(responseCode = "200", description = "Charger found")
    @ApiResponse(responseCode = "404", description = "Does not exist or was decommissioned",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.NOT_FOUND)))
    public ChargerResponse get(@Parameter(description = "Charger id") @PathVariable UUID id) {
        return ChargerResponse.from(service.get(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a charger (ADMIN)",
            description = "Replaces name, location, power and connector; `status` is optional "
                    + "(AVAILABLE or OUT_OF_SERVICE). The status cannot change while a session is in progress.")
    @ApiResponse(responseCode = "200", description = "Charger updated")
    @ApiResponse(responseCode = "400", description = "Invalid data",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.VALIDATION)))
    @ApiResponse(responseCode = "403", description = "Role is not ADMIN",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.FORBIDDEN)))
    @ApiResponse(responseCode = "404", description = "Does not exist or was decommissioned",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.NOT_FOUND)))
    @ApiResponse(responseCode = "409", description = "Status change not allowed (session in progress)",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ChargerResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateChargerRequest request) {
        return ChargerResponse.from(service.update(id, request.toCommand()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Decommission a charger (ADMIN)",
            description = "Soft delete: the charger is no longer listed and does not accept sessions, but its history is kept. "
                    + "Not allowed while it has a session in progress.")
    @ApiResponse(responseCode = "204", description = "Charger decommissioned")
    @ApiResponse(responseCode = "403", description = "Role is not ADMIN",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.FORBIDDEN)))
    @ApiResponse(responseCode = "404", description = "Does not exist or was already decommissioned",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.NOT_FOUND)))
    @ApiResponse(responseCode = "409", description = "Has a session in progress",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public void decommission(@PathVariable UUID id) {
        service.decommission(id);
    }
}
