package org.ugop.app.api.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.ugop.app.api.dto.ErrorResponse;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsIllegalArgumentToBadRequest() {
        var response = handler.handleIllegalArgumentException(new IllegalArgumentException("Invalid input"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid input", response.getBody().message());
        assertNotNull(response.getBody().timestamp());
    }

    @Test
    void mapsAccessDeniedToForbidden() {
        var response = handler.handleAccessDeniedException(new AccessDeniedException("Denied"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("Denied", response.getBody().message());
    }

    @Test
    void mapsAuthorizationDeniedToForbidden() {
        var response = handler.handleAccessDeniedException(
                new AuthorizationDeniedException("Denied", mock(AuthorizationResult.class)));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals("Denied", response.getBody().message());
    }

    @Test
    void mapsValidationErrorsToBadRequest() throws Exception {
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.getAllErrors()).thenReturn(
                List.of(new FieldError("request", "email", "must be valid")));
        Method controllerMethod = SampleController.class.getDeclaredMethod("submit", Object.class);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(
                new org.springframework.core.MethodParameter(controllerMethod, 0), bindingResult);

        var response = handler.handleValidationExceptions(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("must be valid", response.getBody().validationErrors().get("email"));
    }

    @Test
    void mapsUnexpectedExceptionToInternalServerError() {
        var response = handler.handleGeneralException(new Exception("internal detail"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertEquals("Une erreur interne s'est produite.", body.message());
        assertNotNull(body.timestamp());
    }

    private static class SampleController {
        void submit(Object request) {}
    }
}
