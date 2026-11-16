package org.ugop.app.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "activities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Activity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActivityType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ActivityStatus status = ActivityStatus.DRAFT;

    @Column(name = "min_age")
    @Builder.Default
    private Integer minAge = 6;

    @Column(name = "max_age")
    @Builder.Default
    private Integer maxAge = 16;

    @Column(name = "max_capacity", nullable = false)
    private Integer maxCapacity;

    @Column(name = "required_animators")
    private Integer requiredAnimators;

    @Column(precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "planning_open_date")
    private LocalDate planningOpenDate;

    @Column(name = "registration_close_date")
    private LocalDate registrationCloseDate;

    @Column(name = "room_id")
    private Long roomId;

    @Column(name = "room_reservation_id")
    private Long roomReservationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "vacation_period")
    private VacationPeriod vacationPeriod;

    @Column(name = "psychologist_name")
    private String psychologistName;

    @Column(name = "cancellation_reason")
    private String cancellationReason;

    @ElementCollection
    @CollectionTable(
            name = "activity_animators",
            joinColumns = @JoinColumn(name = "activity_id")
    )
    @Column(name = "animator_id", nullable = false)
    @Builder.Default
    private Set<Long> animatorIds = new HashSet<>();

    @OneToMany(mappedBy = "activity", cascade = CascadeType.ALL)
    @Builder.Default
    private List<ActivitySession> sessions = new ArrayList<>();

    @PrePersist
    @PreUpdate
    protected void applyBusinessDefaults() {
        if (status == null) {
            status = ActivityStatus.DRAFT;
        }
        if (minAge == null) {
            minAge = 6;
        }
        if (maxAge == null) {
            maxAge = 16;
        }
        if (type == ActivityType.CAFE_PARENTS) {
            maxCapacity = 12;
        }
        if (type == ActivityType.LOISIRS_ETE && price == null) {
            price = new BigDecimal("25.00");
        }
        if (requiredAnimators == null) {
            requiredAnimators = type == ActivityType.LOISIRS_ETE ? 5 : 2;
        }
        if (startDate != null) {
            if (type == ActivityType.LOISIRS_PETITES_VACANCES) {
                registrationCloseDate = startDate.minusWeeks(1);
                planningOpenDate = startDate.minusMonths(1);
            } else if (type == ActivityType.LOISIRS_ETE || type == ActivityType.SEJOUR) {
                registrationCloseDate = startDate.minusMonths(1);
                planningOpenDate = startDate.minusMonths(3);
            }
        }
    }
}
