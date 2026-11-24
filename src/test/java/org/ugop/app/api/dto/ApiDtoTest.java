package org.ugop.app.api.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiDtoTest {

    private static Validator validator;
    private static jakarta.validation.ValidatorFactory validatorFactory;

    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void authenticationAndAccountRequestsValidateRequiredFields() {
        assertTrue(validator.validate(new LoginRequest("invalid", "")).size() >= 2);
        assertTrue(validator.validate(new CreateCollaboratorRequest("", "", "", "")).size() >= 4);
        assertTrue(validator.validate(new ForgotPasswordRequest("invalid")).size() >= 1);
        assertTrue(validator.validate(new RegisterRequest("bad", "weak", "", "", "123")).size() >= 5);
        assertTrue(validator.validate(new SetPasswordRequest("", "weak")).size() >= 2);
        assertTrue(validator.validate(new ResetPasswordRequest("", "weak")).size() >= 2);
        assertTrue(validator.validate(new LoginRequest("valid@example.com", "secret")).isEmpty());
    }

    @Test
    void memberAndPaymentRequestsEnforceTheirConstraints() {
        CreateMemberRequest newMember = new CreateMemberRequest(
                "Ada", "Lovelace", "ada@example.com", null, null, null);
        assertEquals(false, newMember.sejour());
        assertTrue(validator.validate(newMember).isEmpty());
        assertTrue(validator.validate(new MemberRequest(null, "", "", "invalid",
                null, null, null)).size() >= 3);
        assertTrue(validator.validate(new PaymentRequest(null, BigDecimal.ZERO, "")).size() >= 3);
        assertTrue(validator.validate(new SubscriptionRequest(null, "", BigDecimal.ZERO)).size() >= 3);
        assertTrue(validator.validate(new PlannedAttendanceDTO(null, true)).size() == 1);
        assertTrue(validator.validate(new RegistrationRequest(null, null, null, null, null, null)).size() >= 2);
    }

    @Test
    void requestRecordsRetainTheirValues() {
        RegisterRequest register = new RegisterRequest("ada@example.com", "Strong1!x",
                "Ada", "Lovelace", "0612345678");
        MemberRequest member = new MemberRequest(7L, "Ada", "Lovelace", "ada@example.com",
                "0612345678", LocalDate.of(1990, 1, 1), "ACTIVE");
        PaymentRequest payment = new PaymentRequest(8L, new BigDecimal("25.50"), "CASH");
        RegistrationRequest registration = new RegistrationRequest(1L, 2L, 3L, true, 2, "doc.pdf");
        SubscriptionRequest subscription = new SubscriptionRequest(1L, "2026", new BigDecimal("100"));
        PlannedAttendanceDTO attendance = new PlannedAttendanceDTO(LocalDate.of(2026, 8, 1), true);

        assertEquals("ada@example.com", register.email());
        assertEquals(7L, member.familyId());
        assertEquals(new BigDecimal("25.50"), payment.amount());
        assertEquals(3L, registration.activityId());
        assertEquals("2026", subscription.season());
        assertTrue(attendance.present());
    }

    @Test
    void responseRecordsExposeTheirValues() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        AuthResponse auth = new AuthResponse("jwt", "a@b.com", "Ada", "Lovelace", "ADMIN");
        DashboardStatsDTO stats = new DashboardStatsDTO(1, 0, 1, 0, 1, 2, Map.of("SPORT", 1L));
        MemberResponse member = new MemberResponse(1L, 2L, "Ada", "Lovelace", "a@b.com",
                null, null, false, "PENDING", null, now);
        PaymentResponse payment = new PaymentResponse(1L, 2L, new BigDecimal("10"), "CASH", now);
        PlanningStatusResponse planning = new PlanningStatusResponse(1L, "Activity", "SPORT", true,
                "Editable", java.util.List.of());
        RegistrationResponse registration = new RegistrationResponse(1L, 2L, 3L, 4L,
                "Activity", "PENDING", false, 1, null, now);
        SubscriptionResponse subscription = new SubscriptionResponse(1L, 2L, "2026",
                new BigDecimal("10"), "PAID", now);
        UserResponse user = new UserResponse(1L, "a@b.com", "Ada", "Lovelace", "ADMIN", true, now);

        assertEquals("jwt", auth.token());
        assertEquals(1L, stats.totalRegistrations());
        assertEquals("Ada", member.firstName());
        assertEquals(2L, payment.subscriptionId());
        assertEquals(1L, planning.registrationId());
        assertEquals("PENDING", registration.status());
        assertEquals("2026", subscription.season());
        assertTrue(user.enabled());
    }

    @Test
    void errorResponseFactoriesPopulateErrorAndValidationFields() {
        ErrorResponse error = ErrorResponse.of(400, "Bad Request", "Invalid");
        ErrorResponse validationError = ErrorResponse.ofValidation(400, "Bad Request", Map.of("email", "invalid"));

        assertEquals("Invalid", error.message());
        assertNotNull(error.timestamp());
        assertEquals(Map.of("email", "invalid"), validationError.validationErrors());
        assertNotNull(validationError.timestamp());
    }
}
