package org.ugop.app.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import jakarta.persistence.EntityNotFoundException;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.ugop.app.api.dto.ActivityAnimatorAssignmentResponse;
import org.ugop.app.api.dto.ActivityRequest;
import org.ugop.app.api.dto.ActivityResponse;
import org.ugop.app.api.dto.ActivitySessionRequest;
import org.ugop.app.api.dto.AttendanceListResponse;
import org.ugop.app.api.dto.AttendanceUpdateRequest;
import org.ugop.app.api.exception.AnimatorScheduleConflictException;
import org.ugop.app.api.exception.RoomUnavailableException;
import org.ugop.app.application.port.ActivityNotificationPort;
import org.ugop.app.application.port.RegistrationOpeningPort;
import org.ugop.app.application.port.RoomReservationServicePort;
import org.ugop.app.infrastructure.persistence.Activity;
import org.ugop.app.infrastructure.persistence.ActivityRepository;
import org.ugop.app.infrastructure.persistence.ActivitySession;
import org.ugop.app.infrastructure.persistence.ActivitySessionRepository;
import org.ugop.app.infrastructure.persistence.ActivityStatus;
import org.ugop.app.infrastructure.persistence.ActivityType;
import org.ugop.app.infrastructure.persistence.AttendanceContext;
import org.ugop.app.infrastructure.persistence.RegistrationRepository;
import org.ugop.app.infrastructure.persistence.RegistrationStatus;
import org.ugop.app.infrastructure.persistence.SessionAttendance;
import org.ugop.app.infrastructure.persistence.SessionAttendanceRepository;
import org.ugop.app.infrastructure.persistence.VacationPeriod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

    @Test
    void shouldReadActivityCatalogAndManageAnimatorAndRoomAssignments() {
        Activity activity = Activity.builder()
                .id(60L).title("Atelier").type(ActivityType.ATELIER_MERCREDI)
                .status(ActivityStatus.PUBLISHED).requiredAnimators(3)
                .animatorIds(new java.util.HashSet<>(Set.of(5L))).build();
        when(activityRepository.findById(60L)).thenReturn(Optional.of(activity));
        when(activityRepository.findByStatus(ActivityStatus.PUBLISHED)).thenReturn(List.of(activity));
        when(activityRepository.findAll()).thenReturn(List.of(activity));
        when(activityRepository.searchActivities(false, null, null, null, null)).thenReturn(List.of(activity));
        when(activityRepository.findBusyAnimatorIdsOnPeriod(60L, null, null)).thenReturn(Set.of(7L));

        assertEquals(1, activityService.getCatalogForParents().size());
        assertEquals(1, activityService.getAllActivitiesForStaff().size());
        assertEquals(1, activityService.searchActivities(null, null, null, null, false).size());
        assertEquals(activity.getTitle(), activityService.getActivityById(60L).title());
        ActivityAnimatorAssignmentResponse assignment = activityService.getActivityAnimatorStatus(60L);
        assertEquals(Set.of(5L), assignment.assignedAnimatorIds());
        assertEquals(2, assignment.remainingAnimatorsNeeded());
        assertEquals(List.of(6L, 8L), activityService.getAvailableAnimatorsForActivity(
                60L, List.of(5L, 6L, 7L, 8L, 6L)));

        ActivityResponse assigned = activityService.assignAnimators(60L, Set.of(5L, 6L));
        assertEquals(Set.of(5L, 6L), assigned.animatorIds());
        assertEquals(60L, activityService.assignRoom(60L, 9L).id());
        assertEquals(9L, activity.getRoomId());
        assertThrows(IllegalArgumentException.class,
                () -> activityService.getAvailableAnimatorsForActivity(60L, null));
    }

    @Test
    void shouldCreateStayAndRejectInvalidStayData() {
        ActivityResponse response = activityService.createStay(
                "Séjour d'été", "Description", VacationPeriod.ETE_JUILLET,
                LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 5),
                new BigDecimal("100.00"), 12);

        assertEquals(ActivityStatus.DRAFT, response.status());
        assertEquals(12, captureSavedActivity().getMaxCapacity());
        assertThrows(IllegalArgumentException.class, () -> activityService.createStay(
                "Séjour", "Description", null, LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 2), new BigDecimal("10.00"), 10));
        assertThrows(IllegalArgumentException.class, () -> activityService.createStay(
                "Séjour", "Description", VacationPeriod.ETE_JUILLET, LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 2), BigDecimal.ZERO, 10));
        assertThrows(IllegalArgumentException.class, () -> activityService.createStay(
                " ", "Description", VacationPeriod.ETE_JUILLET, LocalDate.of(2026, 9, 1),
                LocalDate.of(2026, 9, 2), new BigDecimal("10.00"), 10));
        assertThrows(IllegalArgumentException.class, () -> activityService.createStay(
                "Séjour", "Description", VacationPeriod.ETE_JUILLET, LocalDate.of(2026, 9, 2),
                LocalDate.of(2026, 9, 1), new BigDecimal("10.00"), 10));
    }

    @Test
    void shouldAddSessionAndPlanCafeParentsSession() {
        Activity cafe = Activity.builder()
                .id(70L).type(ActivityType.CAFE_PARENTS).status(ActivityStatus.DRAFT)
                .sessions(new java.util.ArrayList<>()).build();
        when(activityRepository.findById(70L)).thenReturn(Optional.of(cafe));

        ActivityResponse response = activityService.addSession(70L, new ActivitySessionRequest(
                LocalDate.of(2027, 1, 13), LocalTime.of(9, 0), LocalTime.of(10, 0), "Sujet"));
        assertEquals(70L, response.id());
        assertEquals(1, cafe.getSessions().size());
        assertEquals(12, activityService.planCafeParentsSession(
                70L, LocalDate.of(2027, 1, 16), "Sujet", "Dr Martin").getMaxCapacity());
        assertThrows(IllegalArgumentException.class, () -> activityService.addSession(70L,
                new ActivitySessionRequest(LocalDate.of(2027, 1, 13),
                        LocalTime.of(10, 0), LocalTime.of(9, 0), null)));
        assertThrows(IllegalArgumentException.class, () -> activityService.addSession(70L, null));
        assertThrows(IllegalArgumentException.class, () -> activityService.planCafeParentsSession(
                70L, LocalDate.of(2027, 1, 17), "Sujet", "Dr Martin"));

        Activity other = Activity.builder().id(71L).type(ActivityType.SEJOUR).build();
        when(activityRepository.findById(71L)).thenReturn(Optional.of(other));
        assertThrows(IllegalArgumentException.class, () -> activityService.planCafeParentsSession(
                71L, LocalDate.of(2027, 1, 16), "Sujet", "Dr Martin"));
    }

    @Test
    void shouldManageSessionAnimatorAvailabilityAndRegistrationOpening() {
        Activity activity = Activity.builder().id(80L).build();
        ActivitySession session = ActivitySession.builder()
                .id(81L).activity(activity).sessionDate(LocalDate.of(2027, 1, 16))
                .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(10, 0))
                .animatorIds(Set.of()).build();
        when(activitySessionRepository.findById(81L)).thenReturn(Optional.of(session));
        when(activitySessionRepository.findBusyAnimatorIds(session.getSessionDate(),
                session.getStartTime(), session.getEndTime())).thenReturn(Set.of(2L));
        when(activitySessionRepository.findBusyAnimatorIdsForOtherSessions(81L,
                session.getSessionDate(), session.getStartTime(), session.getEndTime())).thenReturn(Set.of(3L));
        when(registrationOpeningPort.openSessionForRegistration(
                81L, 80L, session.getSessionDate(), null, false)).thenReturn(true, false);

        assertEquals(Set.of(1L), activityService.getAvailableAnimatorsForSession(81L, List.of(1L, 2L)));
        assertThrows(IllegalArgumentException.class,
                () -> activityService.assignAnimatorsToSession(81L, Set.of(3L)));
        assertEquals(Set.of(1L), activityService.assignAnimatorsToSession(81L, Set.of(1L)).getAnimatorIds());
        assertTrue(activityService.openSessionRegistrations(81L).getIsOpenForRegistration());
        assertThrows(IllegalStateException.class, () -> activityService.openSessionRegistrations(81L));
        assertThrows(IllegalArgumentException.class,
                () -> activityService.getAvailableAnimatorsForSession(81L, null));
        assertTrue(activityService.assignAnimatorsToSession(81L, null).getAnimatorIds().isEmpty());
    }

    @Test
    void shouldReturnSessionAttendanceAndValidateUnknownChildren() {
        Activity activity = Activity.builder().id(90L).build();
        ActivitySession session = ActivitySession.builder()
                .id(91L).activity(activity).sessionDate(LocalDate.of(2027, 2, 1)).build();
        SessionAttendance attendance = SessionAttendance.builder()
                .id(92L).session(session).childId(93L).attendanceContext(AttendanceContext.SEJOUR)
                .isPresent(false).build();
        when(activitySessionRepository.findById(91L)).thenReturn(Optional.of(session));
        when(sessionAttendanceRepository.findBySessionIdOrderByIdAsc(91L)).thenReturn(List.of(attendance));
        when(registrationOpeningPort.getValidatedChildrenForActivityOnDate(90L, session.getSessionDate()))
                .thenReturn(List.of(new RegistrationOpeningPort.EnrolledChildProjection(
                        93L, "Dana Martin", AttendanceContext.SEJOUR)));

        AttendanceListResponse result = activityService.getSessionAttendanceList(91L);
        assertTrue(result.associationChildren().isEmpty());
        assertEquals("Dana Martin", result.stayChildren().get(0).childFullName());
        when(sessionAttendanceRepository.findBySessionIdAndChildId(91L, 94L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> activityService.recordSessionAttendances(
                91L, List.of(new AttendanceUpdateRequest(94L, true))));
        assertThrows(IllegalArgumentException.class,
                () -> activityService.recordSessionAttendances(91L, null));
        assertThrows(EntityNotFoundException.class, () -> activityService.getSessionAttendanceList(999L));
    }

    @Test
    void shouldGenerateAndMarkLegacySessionAttendance() {
        Activity activity = Activity.builder().id(100L).build();
        ActivitySession session = ActivitySession.builder().id(101L).activity(activity).build();
        SessionAttendance existing = SessionAttendance.builder()
                .id(102L).session(session).childId(103L).build();
        when(activitySessionRepository.findById(101L)).thenReturn(Optional.of(session));
        when(sessionAttendanceRepository.existsBySessionIdAndChildId(101L, 103L)).thenReturn(false);
        when(sessionAttendanceRepository.existsBySessionIdAndChildId(101L, 104L)).thenReturn(true);
        when(sessionAttendanceRepository.findBySessionId(101L)).thenReturn(List.of(existing));
        when(sessionAttendanceRepository.findBySessionIdAndChildId(101L, 103L))
                .thenReturn(Optional.of(existing));

        assertEquals(1, activityService.generateAttendanceList(101L, List.of(103L, 104L)).size());
        assertEquals(1, activityService.markAttendance(
                101L, List.of(new AttendanceUpdateRequest(103L, true))).size());
        assertTrue(existing.getIsPresent());
        assertNotNull(existing.getRecordedAt());
        assertThrows(IllegalArgumentException.class,
                () -> activityService.generateAttendanceList(101L, null));
        assertThrows(IllegalArgumentException.class,
                () -> activityService.markAttendance(101L, List.of(new AttendanceUpdateRequest(103L, null))));
    }

    @Test
    void shouldRejectInvalidActivityStateChangesAndScheduleInputs() {
        Activity published = Activity.builder().id(110L).type(ActivityType.ATELIER_MERCREDI)
                .status(ActivityStatus.PUBLISHED).build();
        when(activityRepository.findById(110L)).thenReturn(Optional.of(published));

        assertThrows(IllegalStateException.class, () -> activityService.publishActivity(110L));
        assertThrows(IllegalArgumentException.class, () -> activityService.cancelActivity(110L, " "));
        assertThrows(IllegalArgumentException.class,
                () -> activityService.assignAnimatorToActivity(110L, null));

        Activity cancelled = Activity.builder().id(111L).status(ActivityStatus.CANCELLED)
                .animatorIds(new java.util.HashSet<>()).build();
        when(activityRepository.findById(111L)).thenReturn(Optional.of(cancelled));
        assertThrows(IllegalStateException.class, () -> activityService.assignAnimatorToActivity(111L, 1L));
        assertThrows(IllegalStateException.class, () -> activityService.updateActivity(111L,
                request(ActivityType.ATELIER_MERCREDI, null, 6, 16, null, null)));
        assertThrows(IllegalArgumentException.class, () -> activityService.createActivity(null));
        assertThrows(IllegalArgumentException.class,
                () -> activityService.updateActivity(110L, null));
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
