package com.emob.chargers.api.v1.auth;

import com.emob.chargers.api.v1.ApiErrorExamples;
import com.emob.chargers.infrastructure.security.JwtTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "JWT token issuance")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService tokenService;

    public AuthController(AuthenticationManager authenticationManager, JwtTokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @PostMapping("/token")
    @SecurityRequirements
    @Operation(summary = "Get a JWT",
            description = "Validates username and password and returns a signed JWT (HS256) with the user's role. "
                    + "Development users: `admin`/`admin123` (ADMIN) and `operator`/`operator123` (OPERATOR). "
                    + "Copy `accessToken` and paste it into the Swagger UI **Authorize** button.")
    @ApiResponse(responseCode = "200", description = "Token issued")
    @ApiResponse(responseCode = "400", description = "Missing credentials",
            content = @Content(mediaType = "application/problem+json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = ApiErrorExamples.VALIDATION)))
    @ApiResponse(responseCode = "401", description = "Wrong credentials",
            content = @Content(mediaType = "application/problem+json", schema = @io.swagger.v3.oas.annotations.media.Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = """
                            {"title": "Unauthorized", "status": 401, "detail": "Invalid username or password", "instance": "/api/v1/auth/token"}""")))
    public TokenResponse token(@Valid @RequestBody TokenRequest request) {
        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        var issued = tokenService.issue(authentication);
        return new TokenResponse(issued.token(), "Bearer", issued.expiresIn(), issued.roles());
    }
}
