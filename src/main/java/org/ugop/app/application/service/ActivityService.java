package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.api.dto.ActivityRequest;
import org.ugop.app.api.dto.ActivityResponse;
import org.ugop.app.api.dto.ActivitySessionRequest;
import org.ugop.app.api.dto.AttendanceUpdateRequest;
import org.ugop.app.infrastructure.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@Transactional
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final ActivitySessionRepository activitySessionRepository;
    private final SessionAttendanceRepository sessionAttendanceRepository;
    private final RegistrationRepository registrationRepository;

    public ActivityResponse createActivity(ActivityRequest request) {
        validateAgeRange(request);

        Activity activity = Activity.builder()
                .title(request.title())
                .description(request.description())
                .type(request.type())
                .status(ActivityStatus.DRAFT)
                .minAge(request.minAge() == null ? 6 : request.minAge())
                .maxAge(request.maxAge() == null ? 16 : request.maxAge())
                .maxCapacity(request.type() == ActivityType.CAFE_PARENTS ? 12 : request.maxCapacity())
                .price(resolvePrice(request.type(), request.price()))
                .startDate(request.startDate())
                .endDate(request.endDate())
                .roomId(request.roomId())
                .psychologistName(request.psychologistName())
                .build();

        return toResponse(activityRepository.save(activity));
    }

    public ActivityResponse updateActivity(Long id, ActivityRequest request) {
        Activity activity = getActivity(id);
        validateAgeRange(request);

        activity.setTitle(request.title());
        activity.setDescription(request.description());
        activity.setType(request.type());
        activity.setStatus(ActivityStatus.CANCELLED);
        activity.setMinAge(request.minAge() == null ? 6 : request.minAge());
        activity.setMaxAge(request.maxAge() == null ? 16 : request.maxAge());
        activity.setMaxCapacity(request.type() == ActivityType.CAFE_PARENTS ? 12 : request.maxCapacity());
        activity.setPrice(resolvePrice(request.type(), request.price()));
        activity.setStartDate(request.startDate());
        activity.setEndDate(request.endDate());
        activity.setRoomId(request.roomId());
        activity.setPsychologistName(request.psychologistName());

        return toResponse(activityRepository.save(activity));
    }

    public ActivityResponse cancelActivity(Long id) {
        Activity activity = getActivity(id);
        activity.setStatus(ActivityStatus.CANCELLED);
        return toResponse(activityRepository.save(activity));
    }

    public ActivityResponse publishActivity(Long id) {
        Activity activity = getActivity(id);
        if (activity.getStatus() != ActivityStatus.DRAFT) {
            throw new IllegalStateException("Seule une activité en brouillon peut être publiée.");
        }
        activity.setStatus(ActivityStatus.PUBLISHED);
        return toResponse(activityRepository.save(activity));
    }

    public ActivityResponse assignAnimators(Long activityId, Set<Long> animatorIds) {
        Activity activity = getActivity(activityId);
        activity.setAnimatorIds(animatorIds == null ? Set.of() : Set.copyOf(animatorIds));
        return toResponse(activityRepository.save(activity));
    }

    public ActivityResponse assignRoom(Long activityId, Long roomId) {
        Activity activity = getActivity(activityId);
        activity.setRoomId(roomId);
        return toResponse(activityRepository.save(activity));
    }

    public ActivityResponse addSession(Long activityId, ActivitySessionRequest request) {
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

    public List<SessionAttendance> generateAttendanceList(Long sessionId, List<Long> enrolledChildIds) {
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
        ActivitySession session = getSession(sessionId);
        for (AttendanceUpdateRequest update : updates) {
            if (update.childId() == null || update.isPresent() == null) {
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

    private ActivitySession getSession(Long id) {
        return activitySessionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Séance introuvable : " + id));
    }

    private void validateAgeRange(ActivityRequest request) {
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
