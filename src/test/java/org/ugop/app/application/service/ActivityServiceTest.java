package org.ugop.app.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.ugop.app.api.dto.*;
import org.ugop.app.api.exception.AnimatorScheduleConflictException;
import org.ugop.app.api.exception.RoomUnavailableException;
import org.ugop.app.application.port.ActivityNotificationPort;
import org.ugop.app.application.port.RegistrationOpeningPort;
import org.ugop.app.application.port.RoomReservationServicePort;
import org.ugop.app.infrastructure.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock
    private ActivityRepository activityRepository;
    @Mock
    private ActivitySessionRepository activitySessionRepository;
    @Mock
    private SessionAttendanceRepository sessionAttendanceRepository;
    @Mock
    private RegistrationRepository registrationRepository;
    @Mock
    private RoomReservationServicePort roomReservationServicePort;
    @Mock
    private RegistrationOpeningPort registrationOpeningPort;
    @Mock
    private ActivityNotificationPort activityNotificationPort;

    @InjectMocks
    private ActivityService activityService;

    @BeforeEach
    void setUp() {
        lenient().when(activityRepository.save(any(Activity.class)))
                .thenAnswer(invocation -> (Activity) invocation.getArgument(0));
        lenient().when(activitySessionRepository.save(any(ActivitySession.class)))
                .thenAnswer(invocation -> (ActivitySession) invocation.getArgument(0));
    }

    @Test
    void shouldCreateActivityInDraftWhenRoomIsAvailable() {
        ActivityRequest request = request(ActivityType.ATELIER_MERCREDI, 3L, null, null,
                LocalDate.of(2027, 1, 13), LocalDate.of(2027, 6, 30));
        when(roomReservationServicePort.isRoomAvailable(3L, request.startDate(), request.endDate()))
                .thenReturn(true);
        when(roomReservationServicePort.reserveRoomForActivity(
                3L, request.title(), request.startDate(), request.endDate())).thenReturn(91L);

        ActivityResponse response = activityService.createActivity(request);

        verify(activityRepository).save(argThat(activity ->
                activity.getStatus() == ActivityStatus.DRAFT
                        && activity.getRoomId().equals(3L)
                        && activity.getRoomReservationId().equals(91L)));
        verify(roomReservationServicePort).reserveRoomForActivity(
                3L, request.title(), request.startDate(), request.endDate());
        assertEquals(ActivityStatus.DRAFT, response.status());
    }

    @Test
    void shouldThrowRoomUnavailableExceptionWhenRoomIsBusy() {
        ActivityRequest request = request(ActivityType.ATELIER_MERCREDI, 3L, null, null,
                LocalDate.of(2027, 1, 13), LocalDate.of(2027, 6, 30));
        when(roomReservationServicePort.isRoomAvailable(3L, request.startDate(), request.endDate()))
                .thenReturn(false);

        assertThrows(RoomUnavailableException.class, () -> activityService.createActivity(request));

        verify(roomReservationServicePort, never()).reserveRoomForActivity(
                anyLong(), anyString(), any(), any());
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    void shouldEnforceBusinessRulesForCafeParentsAndSummerCamp() {
        ActivityResponse cafeResponse = activityService.createActivity(request(
                ActivityType.CAFE_PARENTS, null, null, null,
                LocalDate.of(2027, 1, 9), LocalDate.of(2027, 1, 9)));
        Activity cafe = captureSavedActivity();
        assertEquals(ActivityStatus.DRAFT, cafeResponse.status());
        assertEquals(12, cafe.getMaxCapacity());

        reset(activityRepository);
        when(activityRepository.save(any(Activity.class)))
                .thenAnswer(invocation -> (Activity) invocation.getArgument(0));
        ActivityRequest summerRequest = new ActivityRequest(
                "Séjour d'été", "Description", ActivityType.LOISIRS_ETE,
                6, 16, 25, null,
                LocalDate.of(2027, 7, 15), LocalDate.of(2027, 7, 29),
                null, null, null);
        activityService.createActivity(summerRequest);

        Activity summer = captureSavedActivity();
        assertEquals(new BigDecimal("25.00"), summer.getPrice());
        assertEquals(5, summer.getRequiredAnimators());
        assertEquals(LocalDate.of(2027, 4, 15), summer.getPlanningOpenDate());
        assertEquals(LocalDate.of(2027, 6, 15), summer.getRegistrationCloseDate());
    }

    @Test
    void shouldRejectInvalidAgeRangeOutside6To16() {
        assertThrows(IllegalArgumentException.class, () -> activityService.createActivity(
                request(ActivityType.ATELIER_MERCREDI, null, 5, 10, null, null)));
        assertThrows(IllegalArgumentException.class, () -> activityService.createActivity(
                request(ActivityType.ATELIER_MERCREDI, null, 6, 17, null, null)));
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    void shouldRejectStayBeforeSeptember2026() {
        assertThrows(IllegalArgumentException.class, () -> activityService.createStay(
                "Séjour", "Description", VacationPeriod.HIVER_FEVRIER,
                LocalDate.of(2026, 8, 31), LocalDate.of(2026, 9, 5),
                new BigDecimal("100.00"), 20));
        verify(activityRepository, never()).save(any(Activity.class));
    }

    @Test
    void shouldPublishStayAndSyncEnrollmentFormOption() {
        Activity stay = Activity.builder()
                .id(8L)
                .title("Séjour d'hiver")
                .type(ActivityType.SEJOUR)
                .status(ActivityStatus.DRAFT)
                .vacationPeriod(VacationPeriod.HIVER_FEVRIER)
                .startDate(LocalDate.of(2027, 2, 15))
                .endDate(LocalDate.of(2027, 2, 20))
                .price(new BigDecimal("250.00"))
                .maxCapacity(15)
                .build();
        when(activityRepository.findById(8L)).thenReturn(Optional.of(stay));
        when(registrationOpeningPort.registerStayOptionInEnrollmentForm(
                anyLong(), anyString(), any(), any(), any(), any(), anyInt())).thenReturn(true);

        ActivityResponse response = activityService.publishActivity(8L);

        assertEquals(ActivityStatus.PUBLISHED, stay.getStatus());
        assertEquals(ActivityStatus.PUBLISHED, response.status());
        verify(registrationOpeningPort).registerStayOptionInEnrollmentForm(
                8L, "Séjour d'hiver", VacationPeriod.HIVER_FEVRIER,
                stay.getStartDate(), stay.getEndDate(), stay.getPrice(), 15);
    }

    @Test
    void shouldNotifyParentsOnUpdateAndCancelWithReason() {
        Activity activity = Activity.builder()
                .id(12L).title("Atelier initial").type(ActivityType.ATELIER_MERCREDI)
                .status(ActivityStatus.PUBLISHED).minAge(6).maxAge(16).maxCapacity(20)
                .animatorIds(new java.util.HashSet<>()).build();
        when(activityRepository.findById(12L)).thenReturn(Optional.of(activity));
        when(registrationOpeningPort.getValidatedParentIdsForActivity(12L)).thenReturn(List.of(101L, 102L));

        activityService.updateActivity(12L, request(
                ActivityType.ATELIER_MERCREDI, null, 6, 16, null, null));
        verify(activityNotificationPort).notifyParentsOfActivityModification(
                12L, "Atelier UGOP", List.of(101L, 102L));
        assertEquals(ActivityStatus.PUBLISHED, activity.getStatus());

        ActivityResponse cancelled = activityService.cancelActivity(12L, "Fermeture exceptionnelle");
        assertEquals(ActivityStatus.CANCELLED, cancelled.status());
        assertEquals("Fermeture exceptionnelle", activity.getCancellationReason());
        verify(registrationOpeningPort).notifyActivityCancelledToRegistrations(
                12L, "Fermeture exceptionnelle");
        verify(activityNotificationPort).notifyParentsOfActivityCancellation(
                12L, "Atelier UGOP", "Fermeture exceptionnelle", List.of(101L, 102L));
    }

    @Test
    void shouldAssignAnimatorAndComputeRemainingCount() {
        Activity activity = Activity.builder()
                .id(20L).type(ActivityType.ATELIER_MERCREDI).status(ActivityStatus.DRAFT)
                .startDate(LocalDate.of(2027, 1, 1)).endDate(LocalDate.of(2027, 1, 31))
                .requiredAnimators(3).animatorIds(new java.util.HashSet<>(Set.of(5L))).build();
        when(activityRepository.findById(20L)).thenReturn(Optional.of(activity));
        when(activityRepository.findBusyAnimatorIdsOnPeriod(20L, activity.getStartDate(), activity.getEndDate()))
                .thenReturn(Set.of());

        ActivityAnimatorAssignmentResponse result = activityService.assignAnimatorToActivity(20L, 6L);

        assertEquals(Set.of(5L, 6L), result.assignedAnimatorIds());
        assertEquals(1, result.remainingAnimatorsNeeded());
    }

    @Test
    void shouldRejectAnimatorAssignmentOnScheduleConflict() {
        Activity activity = Activity.builder()
                .id(20L).type(ActivityType.ATELIER_MERCREDI).status(ActivityStatus.DRAFT)
                .startDate(LocalDate.of(2027, 1, 1)).endDate(LocalDate.of(2027, 1, 31))
                .requiredAnimators(2).animatorIds(new java.util.HashSet<>()).build();
        when(activityRepository.findById(20L)).thenReturn(Optional.of(activity));
        when(activityRepository.findBusyAnimatorIdsOnPeriod(20L, activity.getStartDate(), activity.getEndDate()))
                .thenReturn(Set.of(6L));

        assertThrows(AnimatorScheduleConflictException.class,
                () -> activityService.assignAnimatorToActivity(20L, 6L));
        assertTrue(activity.getAnimatorIds().isEmpty());
    }

    @Test
    void shouldFilterPublishedOnlyForParentsInSearchAndDetail() {
        Activity published = Activity.builder()
                .id(31L).title("Publié").type(ActivityType.ATELIER_MERCREDI)
                .status(ActivityStatus.PUBLISHED).maxCapacity(10).animatorIds(Set.of()).build();
        when(activityRepository.searchActivities(
                true, null, null, null, null)).thenReturn(List.of(published));
        when(registrationRepository.countByActivityIdAndStatus(31L, RegistrationStatus.VALIDATED)).thenReturn(2L);

        List<ActivityResponse> results = activityService.searchActivities(null, null, null, null, true);

        assertEquals(1, results.size());
        assertEquals(ActivityStatus.PUBLISHED, results.get(0).status());
        assertEquals(8, results.get(0).remainingPlaces());
        verify(activityRepository).searchActivities(true, null, null, null, null);

        Activity draft = Activity.builder().id(32L).status(ActivityStatus.DRAFT).build();
        when(activityRepository.findById(32L)).thenReturn(Optional.of(draft));
        assertThrows(AccessDeniedException.class, () -> activityService.getActivityDetail(32L, true));
    }

    @Test
    void shouldGenerateAndSplitAttendanceListBetweenAssociationAndStay() {
        Activity activity = Activity.builder().id(40L).type(ActivityType.SEJOUR).build();
        ActivitySession session = ActivitySession.builder()
                .id(41L).activity(activity).sessionDate(LocalDate.of(2027, 2, 15))
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0)).build();
        when(activityRepository.findById(40L)).thenReturn(Optional.of(activity));
        when(activitySessionRepository.findByActivityIdAndSessionDate(40L, session.getSessionDate()))
                .thenReturn(List.of(session));
        List<RegistrationOpeningPort.EnrolledChildProjection> enrolledChildren = List.of(
                new RegistrationOpeningPort.EnrolledChildProjection(1L, "Alice Martin", AttendanceContext.ASSOCIATION),
                new RegistrationOpeningPort.EnrolledChildProjection(2L, "Bob Martin", AttendanceContext.SEJOUR));
        when(registrationOpeningPort.getValidatedChildrenForActivityOnDate(40L, session.getSessionDate()))
                .thenReturn(enrolledChildren);
        Map<String, SessionAttendance> attendanceByChildAndContext = new HashMap<>();
        when(sessionAttendanceRepository.findBySessionIdAndChildIdAndAttendanceContext(
                eq(41L), anyLong(), any(AttendanceContext.class))).thenAnswer(invocation -> {
            Long childId = invocation.getArgument(1);
            AttendanceContext context = invocation.getArgument(2);
            return Optional.ofNullable(attendanceByChildAndContext.get(childId + ":" + context));
        });
        when(sessionAttendanceRepository.save(any(SessionAttendance.class))).thenAnswer(invocation -> {
            SessionAttendance attendance = invocation.getArgument(0);
            attendance.setId(attendance.getChildId() + 10);
            attendanceByChildAndContext.put(
                    attendance.getChildId() + ":" + attendance.getAttendanceContext(),
                    attendance);
            return attendance;
        });

        AttendanceListResponse result = activityService.generateAttendanceListForActivity(
                40L, session.getSessionDate());

        assertEquals(1, result.associationChildren().size());
        assertEquals("Alice Martin", result.associationChildren().get(0).childFullName());
        assertEquals(AttendanceContext.ASSOCIATION, result.associationChildren().get(0).context());
        assertEquals(1, result.stayChildren().size());
        assertEquals("Bob Martin", result.stayChildren().get(0).childFullName());
        assertEquals(AttendanceContext.SEJOUR, result.stayChildren().get(0).context());
        verify(sessionAttendanceRepository, times(2)).save(any(SessionAttendance.class));
    }

    @Test
    void shouldRecordSessionAttendancesByAnimator() {
        Activity activity = Activity.builder().id(50L).build();
        ActivitySession session = ActivitySession.builder()
                .id(51L).activity(activity).sessionDate(LocalDate.of(2027, 3, 10)).build();
        SessionAttendance attendance = SessionAttendance.builder()
                .id(52L).session(session).childId(7L).attendanceContext(AttendanceContext.ASSOCIATION)
                .isPresent(false).build();
        when(activitySessionRepository.findById(51L)).thenReturn(Optional.of(session));
        when(sessionAttendanceRepository.findBySessionIdAndChildId(51L, 7L))
                .thenReturn(Optional.of(attendance));
        when(sessionAttendanceRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        when(sessionAttendanceRepository.findBySessionIdOrderByIdAsc(51L)).thenReturn(List.of(attendance));
        when(registrationOpeningPort.getValidatedChildrenForActivityOnDate(50L, session.getSessionDate()))
                .thenReturn(List.of(new RegistrationOpeningPort.EnrolledChildProjection(
                        7L, "Charlie Martin", AttendanceContext.ASSOCIATION)));

        AttendanceListResponse response = activityService.recordSessionAttendances(
                51L, List.of(new AttendanceUpdateRequest(7L, true)));

        assertTrue(attendance.getIsPresent());
        assertNotNull(attendance.getRecordedAt());
        assertEquals("Charlie Martin", response.associationChildren().get(0).childFullName());
        verify(sessionAttendanceRepository).saveAll(argThat(attendances -> {
            var iterator = attendances.iterator();
            return iterator.hasNext()
                    && iterator.next().getRecordedAt() != null
                    && !iterator.hasNext();
        }));
    }

    private ActivityRequest request(
            ActivityType type,
            Long roomId,
            Integer minAge,
            Integer maxAge,
            LocalDate startDate,
            LocalDate endDate) {
        return new ActivityRequest(
                "Atelier UGOP", "Description", type, minAge, maxAge, 20,
                null, startDate, endDate, roomId, null, null);
    }

    private Activity captureSavedActivity() {
        org.mockito.ArgumentCaptor<Activity> captor = org.mockito.ArgumentCaptor.forClass(Activity.class);
        verify(activityRepository).save(captor.capture());
        return captor.getValue();
    }
}
