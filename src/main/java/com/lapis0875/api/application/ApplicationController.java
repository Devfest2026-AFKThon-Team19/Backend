package com.lapis0875.api.application;

import java.util.List;

import com.lapis0875.api.common.ProblemDetailSchema;
import com.lapis0875.api.security.AuthenticatedUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/applications", produces = MediaType.APPLICATION_JSON_VALUE)
public class ApplicationController {

	private static final String PROBLEM = MediaType.APPLICATION_PROBLEM_JSON_VALUE;

	private final ApplicationService applicationService;

	public ApplicationController(ApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Analyze a job posting and memo and save an application")
	@ApiResponse(responseCode = "201", description = "Created")
	@ApiResponse(responseCode = "400", description = "Validation error",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	@ApiResponse(responseCode = "401", description = "Missing/invalid/expired token",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	@ApiResponse(responseCode = "502", description = "AI service unavailable",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	public ApplicationResponse create(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@Valid @RequestBody ApplicationCreateRequest request) {
		return applicationService.create(principal.email(), request);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get a saved application")
	@ApiResponse(responseCode = "200", description = "OK")
	@ApiResponse(responseCode = "400", description = "Invalid application id",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	@ApiResponse(responseCode = "401", description = "Missing/invalid/expired token",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	@ApiResponse(responseCode = "404", description = "Application not found",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	public ApplicationResponse get(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable Long id) {
		return applicationService.get(principal.email(), id);
	}

	@PostMapping("/{id}/drafts")
	@Operation(summary = "Save coaching answers and generate example drafts")
	@ApiResponse(responseCode = "200", description = "OK")
	@ApiResponse(responseCode = "400", description = "Validation or answer id error",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	@ApiResponse(responseCode = "401", description = "Missing/invalid/expired token",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	@ApiResponse(responseCode = "404", description = "Application not found",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	@ApiResponse(responseCode = "502", description = "AI service unavailable",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	public ApplicationResponse createDrafts(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable Long id,
			@Valid @RequestBody DraftCreateRequest request) {
		return applicationService.createDrafts(principal.email(), id, request);
	}

	@GetMapping
	@Operation(summary = "List the caller's applications ordered by deadline")
	@ApiResponse(responseCode = "200", description = "OK")
	@ApiResponse(responseCode = "401", description = "Missing/invalid/expired token",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	public List<ApplicationSummaryResponse> list(@AuthenticationPrincipal AuthenticatedUser principal) {
		return applicationService.list(principal.email());
	}

	@PatchMapping("/{id}/status")
	@Operation(summary = "Update an application's status")
	@ApiResponse(responseCode = "200", description = "OK")
	@ApiResponse(responseCode = "400", description = "Invalid status or forbidden transition",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	@ApiResponse(responseCode = "401", description = "Missing/invalid/expired token",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	@ApiResponse(responseCode = "404", description = "Application not found",
			content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetailSchema.class)))
	public ApplicationResponse updateStatus(
			@AuthenticationPrincipal AuthenticatedUser principal,
			@PathVariable Long id,
			@Valid @RequestBody StatusUpdateRequest request) {
		return applicationService.updateStatus(principal.email(), id, request);
	}
}
