package com.emob.chargers.api.v1;

/** Error response examples reused in the OpenAPI documentation. */
public final class ApiErrorExamples {

    private ApiErrorExamples() {
    }

    public static final String VALIDATION = """
            {
              "type": "about:blank",
              "title": "Validation failed",
              "status": 400,
              "detail": "The request has 1 invalid field(s)",
              "instance": "/api/v1/chargers",
              "errors": [ { "field": "powerKw", "message": "must be greater than 0" } ]
            }""";

    public static final String UNAUTHORIZED = """
            {
              "type": "about:blank",
              "title": "Unauthorized",
              "status": 401,
              "detail": "Authentication is required. Send the 'Authorization: Bearer <token>' header obtained from POST /api/v1/auth/token",
              "instance": "/api/v1/chargers"
            }""";

    public static final String FORBIDDEN = """
            {
              "type": "about:blank",
              "title": "Forbidden",
              "status": 403,
              "detail": "Your role is not allowed to perform this operation",
              "instance": "/api/v1/chargers"
            }""";

    public static final String NOT_FOUND = """
            {
              "type": "about:blank",
              "title": "Resource not found",
              "status": 404,
              "detail": "Charger with id '3fa85f64-5717-4562-b3fc-2c963f66afa6' not found",
              "instance": "/api/v1/chargers/3fa85f64-5717-4562-b3fc-2c963f66afa6"
            }""";

    public static final String DUPLICATE_CODE = """
            {
              "type": "about:blank",
              "title": "Conflict",
              "status": 409,
              "detail": "A charger with code 'CHG-001' already exists",
              "instance": "/api/v1/chargers"
            }""";

    public static final String NOT_AVAILABLE = """
            {
              "type": "about:blank",
              "title": "Conflict",
              "status": 409,
              "detail": "Charger 'CHG-001' is not available to start a session (current status: CHARGING)",
              "instance": "/api/v1/chargers/3fa85f64-5717-4562-b3fc-2c963f66afa6/sessions"
            }""";

    public static final String SESSION_COMPLETED = """
            {
              "type": "about:blank",
              "title": "Conflict",
              "status": 409,
              "detail": "Session '7c9e6679-7425-40de-944b-e07fc1f90ae7' is already completed",
              "instance": "/api/v1/sessions/7c9e6679-7425-40de-944b-e07fc1f90ae7/complete"
            }""";
}
