package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.application.port.ActivityNotificationPort;
import org.ugop.app.application.port.RegistrationOpeningPort;
import org.ugop.app.api.dto.ActivityDetailResponse;
import org.ugop.app.api.dto.ActivityRequest;
import org.ugop.app.api.dto.ActivityResponse;
import org.ugop.app.api.dto.ActivitySessionRequest;
import org.ugop.app.api.dto.AttendanceItemDto;
import org.ugop.app.api.dto.AttendanceListResponse;
import org.ugop.app.api.dto.AttendanceUpdateRequest;
import org.ugop.app.api.dto.ActivityAnimatorAssignmentResponse;
import org.ugop.app.api.exception.AnimatorScheduleConflictException;
import org.ugop.app.api.exception.RoomUnavailableException;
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
import org.ugop.app.application.port.RoomReservationServicePort;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final ActivitySessionRepository activitySessionRepository;
    private final SessionAttendanceRepository sessionAttendanceRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationOpeningPort registrationOpeningPort;
    private final ActivityNotificationPort activityNotificationPort;
    private final RoomReservationServicePort roomReservationServicePort;

    public ActivityResponse createActivity(ActivityRequest request) {
        validateAgeRange(request);

        Long roomReservationId = null;
        if (request.roomId() != null) {
            if (!roomReservationServicePort.isRoomAvailable(
                    request.roomId(), request.startDate(), request.endDate())) {
                throw new RoomUnavailableException();
            }
            roomReservationId = roomReservationServicePort.reserveRoomForActivity(
                    request.roomId(), request.title(), request.startDate(), request.endDate());
        }

        LocalDate planningOpenDate = null;
        LocalDate registrationCloseDate = null;
        if (request.startDate() != null) {
            if (request.type() == ActivityType.LOISIRS_PETITES_VACANCES) {
                planningOpenDate = request.startDate().minusMonths(1);
                registrationCloseDate = request.startDate().minusWeeks(1);
            } else if (request.type() == ActivityType.LOISIRS_ETE || request.type() == ActivityType.SEJOUR) {
                planningOpenDate = request.startDate().minusMonths(3);
                registrationCloseDate = request.startDate().minusMonths(1);
            }
        }

        Integer minAge = request.minAge();
        if (minAge == null) {
            minAge = 6;
        }
        Integer maxAge = request.maxAge();
        if (maxAge == null) {
            maxAge = 16;
        }
        Activity activity = Activity.builder()
                .title(request.title())
                .description(request.description())
                .type(request.type())
                .status(ActivityStatus.DRAFT)
                .minAge(minAge)
                .maxAge(maxAge)
                .maxCapacity(request.type() == ActivityType.CAFE_PARENTS ? 12 : request.maxCapacity())
                .price(resolvePrice(request.type(), request.price()))
                .startDate(request.startDate())
                .endDate(request.endDate())
                .planningOpenDate(planningOpenDate)
                .registrationCloseDate(registrationCloseDate)
                .roomId(request.roomId())
                .roomReservationId(roomReservationId)
                .psychologistName(request.psychologistName())
                .vacationPeriod(request.vacationPeriod())
                .requiredAnimators(request.type() == ActivityType.LOISIRS_ETE ? 5 : 2)
                .build();

        return toResponse(activityRepository.save(activity));
    }

    public ActivityResponse createStay(
            String title,
            String description,
            VacationPeriod vacationPeriod,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal price,
            Integer maxCapacity) {
        if (vacationPeriod == null) {
            throw new IllegalArgumentException("La période de vacances est obligatoire pour un séjour.");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le tarif du séjour doit être supérieur à zéro.");
        }
        if (startDate == null || startDate.isBefore(LocalDate.of(2026, 9, 1))) {
            throw new IllegalArgumentException("La date de début du séjour doit être le 1er septembre 2026 ou ultérieure.");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Le titre du séjour est obligatoire.");
        }
        if (maxCapacity == null || maxCapacity < 1) {
            throw new IllegalArgumentException("La capacité maximale doit être au moins égale à 1.");
        }
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("La date de fin du séjour ne peut pas précéder sa date de début.");
        }

        Activity stay = Activity.builder()
                .title(title)
                .description(description)
                .type(ActivityType.SEJOUR)
                .status(ActivityStatus.DRAFT)
                .minAge(6)
                .maxAge(16)
                .vacationPeriod(vacationPeriod)
                .startDate(startDate)
                .endDate(endDate)
                .price(price)
                .maxCapacity(maxCapacity)
                .roomId(null)
                .roomReservationId(null)
                .build();

        return toResponse(activityRepository.save(stay));
    }

    public ActivityResponse updateActivity(Long id, ActivityRequest request) {
        validateAgeRange(request);
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Activité introuvable : " + id));
        ensureNotCancelled(activity);

        Integer minAge = request.minAge();
        if (minAge == null) {
            minAge = 6;
        }
        Integer maxAge = request.maxAge();
        if (maxAge == null) {
            maxAge = 16;
        }
        activity.setTitle(request.title());
        activity.setDescription(request.description());
        activity.setType(request.type());
        activity.setMinAge(minAge);
        activity.setMaxAge(maxAge);
        activity.setMaxCapacity(request.type() == ActivityType.CAFE_PARENTS ? 12 : request.maxCapacity());
        activity.setPrice(resolvePrice(request.type(), request.price()));
        activity.setStartDate(request.startDate());
        activity.setEndDate(request.endDate());
        activity.setRoomId(request.roomId());
        activity.setPsychologistName(request.psychologistName());
        activity.setVacationPeriod(request.vacationPeriod());

        Activity savedActivity = activityRepository.save(activity);
        List<Long> parentIds = registrationOpeningPort.getValidatedParentIdsForActivity(id);
        if (!parentIds.isEmpty()) {
            activityNotificationPort.notifyParentsOfActivityModification(
                    id,
                    savedActivity.getTitle(),
                    parentIds);
        }
        return toResponse(savedActivity);
    }

    public ActivityResponse cancelActivity(Long id, String cancellationReason) {
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Activité introuvable : " + id));
        ensureNotCancelled(activity);
        if (cancellationReason == null || cancellationReason.isBlank()) {
            throw new IllegalArgumentException("Le motif d'annulation est obligatoire.");
        }
        activity.setStatus(ActivityStatus.CANCELLED);
        activity.setCancellationReason(cancellationReason);
        Activity savedActivity = activityRepository.save(activity);

        List<Long> parentIds = registrationOpeningPort.getValidatedParentIdsForActivity(id);
        registrationOpeningPort.notifyActivityCancelledToRegistrations(id, cancellationReason);
        if (!parentIds.isEmpty()) {
            activityNotificationPort.notifyParentsOfActivityCancellation(
                    id,
                    savedActivity.getTitle(),
                    cancellationReason,
                    parentIds);
        }
        return toResponse(savedActivity);
    }

    public ActivityResponse publishActivity(Long id) {
        Activity activity = getActivity(id);
        if (activity.getStatus() != ActivityStatus.DRAFT) {
            throw new IllegalStateException("Seule une activité en brouillon peut être publiée.");
        }
        if (activity.getType() == ActivityType.SEJOUR) {
            boolean registered = registrationOpeningPort.registerStayOptionInEnrollmentForm(
                    activity.getId(),
                    activity.getTitle(),
                    activity.getVacationPeriod(),
                    activity.getStartDate(),
                    activity.getEndDate(),
                    activity.getPrice(),
                    activity.getMaxCapacity());
            if (!registered) {
                throw new IllegalStateException(
                        "Le module Inscriptions n'a pas pu ajouter le séjour au formulaire d'inscription.");
            }
        }
        activity.setStatus(ActivityStatus.PUBLISHED);
        return toResponse(activityRepository.save(activity));
    }

    public ActivityResponse assignAnimators(Long activityId, Set<Long> animatorIds) {
        Activity activity = getActivity(activityId);
        activity.setAnimatorIds(animatorIds == null ? Set.of() : Set.copyOf(animatorIds));
        return toResponse(activityRepository.save(activity));
    }

    @Transactional(readOnly = true)
    public ActivityAnimatorAssignmentResponse getActivityAnimatorStatus(Long activityId) {
        return ActivityAnimatorAssignmentResponse.fromActivity(getActivity(activityId));
    }

    @Transactional(readOnly = true)
    public List<Long> getAvailableAnimatorsForActivity(Long activityId, List<Long> allAnimatorIds) {
        if (allAnimatorIds == null) {
            throw new IllegalArgumentException("La liste des animateurs est obligatoire.");
        }
        Activity activity = getActivity(activityId);
        Set<Long> busyAnimatorIds = activityRepository.findBusyAnimatorIdsOnPeriod(
                activityId,
                activity.getStartDate(),
                activity.getEndDate());
        Set<Long> unavailableAnimatorIds = new HashSet<>(busyAnimatorIds);
        if (activity.getAnimatorIds() != null) {
            unavailableAnimatorIds.addAll(activity.getAnimatorIds());
        }

        return allAnimatorIds.stream()
                .filter(animatorId -> !unavailableAnimatorIds.contains(animatorId))
                .distinct()
                .toList();
    }

    public ActivityAnimatorAssignmentResponse assignAnimatorToActivity(Long activityId, Long animatorId) {
        if (animatorId == null) {
            throw new IllegalArgumentException("L'identifiant de l'animateur est obligatoire.");
        }
        Activity activity = getActivity(activityId);
        ensureNotCancelled(activity);

        Set<Long> busyAnimatorIds = activityRepository.findBusyAnimatorIdsOnPeriod(
                activityId,
                activity.getStartDate(),
                activity.getEndDate());
        if (busyAnimatorIds.contains(animatorId)) {
            throw new AnimatorScheduleConflictException(
                    "Conflit de créneau : cet animateur est déjà affecté sur cette période");
        }

        if (activity.getAnimatorIds() == null) {
            activity.setAnimatorIds(new HashSet<>());
        }
        activity.getAnimatorIds().add(animatorId);
        return ActivityAnimatorAssignmentResponse.fromActivity(activityRepository.save(activity));
    }

    public ActivityResponse assignRoom(Long activityId, Long roomId) {
        Activity activity = getActivity(activityId);
        activity.setRoomId(roomId);
        return toResponse(activityRepository.save(activity));
    }

    public ActivityResponse addSession(Long activityId, ActivitySessionRequest request) {
        if (request == null || request.sessionDate() == null
                || request.startTime() == null || request.endTime() == null) {
            throw new IllegalArgumentException("La date et les heures de la séance sont obligatoires.");
        }
        Activity activity = getActivity(activityId);
        if (!request.endTime().isAfter(request.startTime())) {
            throw new IllegalArgumentException("L'heure de fin doit être postérieure à l'heure de début.");
        }

        ActivitySession session = ActivitySession.builder()
                .activity(activity)
                .sessionDate(request.sessionDate())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .topic(request.topic())
                .build();
        activity.getSessions().add(session);
        activitySessionRepository.save(session);
        activityRepository.save(activity);
        return toResponse(activity);
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> getCatalogForParents() {
        return activityRepository.findByStatus(ActivityStatus.PUBLISHED).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> getAllActivitiesForStaff() {
        return activityRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ActivityResponse getActivityById(Long id) {
        return toResponse(getActivity(id));
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> searchActivities(
            ActivityType type,
            VacationPeriod vacationPeriod,
            LocalDate fromDate,
            LocalDate toDate,
            boolean isParent) {
        return activityRepository.searchActivities(isParent, type, vacationPeriod, fromDate, toDate)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ActivityDetailResponse getActivityDetail(Long id, boolean isParent) {
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Activité introuvable : " + id));
        if (isParent && activity.getStatus() != ActivityStatus.PUBLISHED) {
            throw new AccessDeniedException("Cette activité n'est pas accessible");
        }
        int enrolledCount = Math.toIntExact(registrationRepository
                .countByActivityIdAndStatus(id, RegistrationStatus.VALIDATED));
        return ActivityDetailResponse.fromEntity(activity, enrolledCount);
    }

    public ActivitySession planCafeParentsSession(
            Long activityId,
            LocalDate sessionDate,
            String topic,
            String psychologistName) {
        Activity activity = getActivity(activityId);
        if (activity.getType() != ActivityType.CAFE_PARENTS) {
            throw new IllegalArgumentException("Cette séance ne peut être planifiée que pour un Café des parents.");
        }
        if (sessionDate == null) {
            throw new IllegalArgumentException("La date de la séance est obligatoire.");
        }
        if (sessionDate.getDayOfWeek() != DayOfWeek.SATURDAY) {
            throw new IllegalArgumentException("Les séances du Café des parents doivent avoir lieu un samedi.");
        }

        ActivitySession session = ActivitySession.builder()
                .activity(activity)
                .sessionDate(sessionDate)
                .startTime(LocalTime.of(10, 30))
                .endTime(LocalTime.of(12, 0))
                .maxCapacity(12)
                .requiresValidMembership(true)
                .topic(topic)
                .psychologistName(psychologistName)
                .build();
        activity.getSessions().add(session);
        return activitySessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public Set<Long> getAvailableAnimatorsForSession(Long sessionId, List<Long> allAnimatorIds) {
        if (allAnimatorIds == null) {
            throw new IllegalArgumentException("La liste des animateurs est obligatoire.");
        }
        ActivitySession session = getSession(sessionId);
        Set<Long> busyAnimatorIds = activitySessionRepository.findBusyAnimatorIds(
                session.getSessionDate(),
                session.getStartTime(),
                session.getEndTime());
        Set<Long> availableAnimatorIds = new HashSet<>(allAnimatorIds);
        availableAnimatorIds.removeAll(busyAnimatorIds);
        return Set.copyOf(availableAnimatorIds);
    }

    public ActivitySession assignAnimatorsToSession(Long sessionId, Set<Long> animatorIds) {
        ActivitySession session = getSession(sessionId);
        Set<Long> selectedAnimatorIds = animatorIds == null ? Set.of() : Set.copyOf(animatorIds);
        Set<Long> busyAnimatorIds = activitySessionRepository.findBusyAnimatorIdsForOtherSessions(
                sessionId,
                session.getSessionDate(),
                session.getStartTime(),
                session.getEndTime());

        Set<Long> conflicts = new HashSet<>(selectedAnimatorIds);
        conflicts.retainAll(busyAnimatorIds);
        if (!conflicts.isEmpty()) {
            throw new IllegalArgumentException("Un ou plusieurs animateurs sont déjà occupés sur ce créneau.");
        }

        session.setAnimatorIds(selectedAnimatorIds);
        return activitySessionRepository.save(session);
    }

    public ActivitySession openSessionRegistrations(Long sessionId) {
        ActivitySession session = getSession(sessionId);
        boolean opened = registrationOpeningPort.openSessionForRegistration(
                session.getId(),
                session.getActivity().getId(),
                session.getSessionDate(),
                session.getMaxCapacity(),
                Boolean.TRUE.equals(session.getRequiresValidMembership()));
        if (!opened) {
            throw new IllegalStateException("Le module Inscriptions n'a pas pu ouvrir les inscriptions pour cette séance.");
        }
        session.setIsOpenForRegistration(true);
        return activitySessionRepository.save(session);
    }

    public AttendanceListResponse generateAttendanceListForActivity(Long activityId, LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("La date de présence est obligatoire.");
        }
        Activity activity = getActivity(activityId);
        List<ActivitySession> sessions = activitySessionRepository.findByActivityIdAndSessionDate(activityId, date);
        if (sessions.isEmpty()) {
            throw new IllegalArgumentException("Aucune séance trouvée pour cette activité à cette date.");
        }
        if (sessions.size() > 1) {
            throw new IllegalArgumentException(
                    "Plusieurs séances sont planifiées pour cette activité à cette date; la liste est ambiguë.");
        }

        ActivitySession session = sessions.get(0);
        List<RegistrationOpeningPort.EnrolledChildProjection> enrolledChildren =
                registrationOpeningPort.getValidatedChildrenForActivityOnDate(activityId, date);
        if (enrolledChildren == null || enrolledChildren.stream().anyMatch(child ->
                child == null || child.childId() == null || child.context() == null)) {
            throw new IllegalStateException("Le module Inscriptions a retourné une liste d'enfants invalide.");
        }

        for (RegistrationOpeningPort.EnrolledChildProjection child : enrolledChildren) {
            if (sessionAttendanceRepository.findBySessionIdAndChildIdAndAttendanceContext(
                    session.getId(), child.childId(), child.context()).isEmpty()) {
                sessionAttendanceRepository.save(SessionAttendance.builder()
                        .session(session)
                        .childId(child.childId())
                        .attendanceContext(child.context())
                        .isPresent(false)
                        .build());
            }
        }

        List<AttendanceItemDto> associationChildren = enrolledChildren.stream()
                .filter(child -> child.context() == AttendanceContext.ASSOCIATION)
                .map(child -> toAttendanceItem(session.getId(), child))
                .toList();
        List<AttendanceItemDto> stayChildren = enrolledChildren.stream()
                .filter(child -> child.context() == AttendanceContext.SEJOUR)
                .map(child -> toAttendanceItem(session.getId(), child))
                .toList();

        return new AttendanceListResponse(
                activity.getId(),
                session.getId(),
                date,
                associationChildren,
                stayChildren);
    }

    private AttendanceItemDto toAttendanceItem(
            Long sessionId,
            RegistrationOpeningPort.EnrolledChildProjection child) {
        SessionAttendance attendance = sessionAttendanceRepository
                .findBySessionIdAndChildIdAndAttendanceContext(sessionId, child.childId(), child.context())
                .orElseThrow(() -> new IllegalStateException("La ligne de présence n'a pas été créée."));
        return new AttendanceItemDto(
                attendance.getId(),
                child.childId(),
                child.childFullName(),
                child.context(),
                attendance.getIsPresent());
    }

    @Transactional(readOnly = true)
    public AttendanceListResponse getSessionAttendanceList(Long sessionId) {
        ActivitySession session = getSessionForAttendance(sessionId);
        List<SessionAttendance> attendances = sessionAttendanceRepository.findBySessionIdOrderByIdAsc(sessionId);
        return toAttendanceListResponse(session, attendances);
    }

    public AttendanceListResponse recordSessionAttendances(
            Long sessionId,
            List<AttendanceUpdateRequest> updates) {
        if (updates == null) {
            throw new IllegalArgumentException("La liste des présences est obligatoire.");
        }
        ActivitySession session = getSessionForAttendance(sessionId);
        List<SessionAttendance> updatedAttendances = updates.stream()
                .map(update -> {
                    if (update.childId() == null || update.isPresent() == null) {
                        throw new IllegalArgumentException("L'identifiant de l'enfant et sa présence sont obligatoires.");
                    }
                    SessionAttendance attendance = sessionAttendanceRepository
                            .findBySessionIdAndChildId(sessionId, update.childId())
                            .orElseThrow(() -> new EntityNotFoundException(
                                    "L'enfant " + update.childId() + " ne figure pas sur la liste de présence de cette séance."));
                    attendance.setIsPresent(update.isPresent());
                    attendance.setRecordedAt(LocalDateTime.now());
                    return attendance;
                })
                .toList();
        sessionAttendanceRepository.saveAll(updatedAttendances);

        return toAttendanceListResponse(
                session,
                sessionAttendanceRepository.findBySessionIdOrderByIdAsc(sessionId));
    }

    private ActivitySession getSessionForAttendance(Long sessionId) {
        return activitySessionRepository.findById(sessionId)
                .orElseThrow(() -> new EntityNotFoundException("Séance introuvable : " + sessionId));
    }

    private AttendanceListResponse toAttendanceListResponse(
            ActivitySession session,
            List<SessionAttendance> attendances) {
        List<RegistrationOpeningPort.EnrolledChildProjection> enrolledChildren =
                registrationOpeningPort.getValidatedChildrenForActivityOnDate(
                        session.getActivity().getId(),
                        session.getSessionDate());
        if (enrolledChildren == null || enrolledChildren.stream().anyMatch(child ->
                child == null || child.childId() == null || child.context() == null)) {
            throw new IllegalStateException("Le module Inscriptions a retourné une liste d'enfants invalide.");
        }
        Map<AttendanceKey, String> childNames = enrolledChildren.stream()
                .collect(Collectors.toMap(
                        child -> new AttendanceKey(child.childId(), child.context()),
                        RegistrationOpeningPort.EnrolledChildProjection::childFullName,
                        (firstName, ignored) -> firstName));

        List<AttendanceItemDto> associationChildren = attendances.stream()
                .filter(attendance -> attendance.getAttendanceContext() == AttendanceContext.ASSOCIATION)
                .map(attendance -> toAttendanceItem(attendance, childNames))
                .toList();
        List<AttendanceItemDto> stayChildren = attendances.stream()
                .filter(attendance -> attendance.getAttendanceContext() == AttendanceContext.SEJOUR)
                .map(attendance -> toAttendanceItem(attendance, childNames))
                .toList();

        return new AttendanceListResponse(
                session.getActivity().getId(),
                session.getId(),
                session.getSessionDate(),
                associationChildren,
                stayChildren);
    }

    private AttendanceItemDto toAttendanceItem(
            SessionAttendance attendance,
            Map<AttendanceKey, String> childNames) {
        return new AttendanceItemDto(
                attendance.getId(),
                attendance.getChildId(),
                childNames.get(new AttendanceKey(attendance.getChildId(), attendance.getAttendanceContext())),
                attendance.getAttendanceContext(),
                attendance.getIsPresent());
    }

    private record AttendanceKey(Long childId, AttendanceContext context) {}

    public List<SessionAttendance> generateAttendanceList(Long sessionId, List<Long> enrolledChildIds) {
        if (enrolledChildIds == null) {
            throw new IllegalArgumentException("La liste des enfants inscrits est obligatoire.");
        }
        ActivitySession session = getSession(sessionId);
        for (Long childId : enrolledChildIds) {
            if (childId == null) {
                throw new IllegalArgumentException("L'identifiant de chaque enfant inscrit est obligatoire.");
            }
            if (!sessionAttendanceRepository.existsBySessionIdAndChildId(sessionId, childId)) {
                sessionAttendanceRepository.save(SessionAttendance.builder()
                        .session(session)
                        .childId(childId)
                        .isPresent(false)
                        .build());
            }
        }
        return sessionAttendanceRepository.findBySessionId(sessionId);
    }

    public List<SessionAttendance> markAttendance(Long sessionId, List<AttendanceUpdateRequest> updates) {
        if (updates == null) {
            throw new IllegalArgumentException("La liste des présences est obligatoire.");
        }
        ActivitySession session = getSession(sessionId);
        for (AttendanceUpdateRequest update : updates) {
            if (update == null || update.childId() == null || update.isPresent() == null) {
                throw new IllegalArgumentException("L'identifiant de l'enfant et sa présence sont obligatoires.");
            }
            SessionAttendance attendance = sessionAttendanceRepository
                    .findBySessionIdAndChildId(sessionId, update.childId())
                    .orElseGet(() -> SessionAttendance.builder()
                            .session(session)
                            .childId(update.childId())
                            .build());
            attendance.setIsPresent(update.isPresent());
            attendance.setRecordedAt(LocalDateTime.now());
            sessionAttendanceRepository.save(attendance);
        }
        return sessionAttendanceRepository.findBySessionId(sessionId);
    }

    private Activity getActivity(Long id) {
        return activityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Activité introuvable : " + id));
    }

    private void ensureNotCancelled(Activity activity) {
        if (activity.getStatus() == ActivityStatus.CANCELLED) {
            throw new IllegalStateException("L'activité est déjà annulée.");
        }
    }

    private ActivitySession getSession(Long id) {
        return activitySessionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Séance introuvable : " + id));
    }

    private void validateAgeRange(ActivityRequest request) {
        if (request == null || request.type() == null) {
            throw new IllegalArgumentException("La demande et le type d'activité sont obligatoires.");
        }
        if (request.type() == ActivityType.CAFE_PARENTS) {
            return;
        }
        int minAge = request.minAge() == null ? 6 : request.minAge();
        int maxAge = request.maxAge() == null ? 16 : request.maxAge();
        if (minAge < 6 || maxAge > 16 || minAge > maxAge) {
            throw new IllegalArgumentException("Les âges doivent être compris entre 6 et 16 ans.");
        }
    }

    private BigDecimal resolvePrice(ActivityType type, BigDecimal price) {
        return type == ActivityType.LOISIRS_ETE && price == null
                ? new BigDecimal("25.00")
                : price;
    }

    private ActivityResponse toResponse(Activity activity) {
        int enrolledCount = Math.toIntExact(registrationRepository
                .countByActivityIdAndStatus(activity.getId(), RegistrationStatus.VALIDATED));
        return ActivityResponse.fromEntity(activity, enrolledCount);
    }
}
