package org.ugop.app.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "activity_sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivitySession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    private String topic;

    @Column(name = "psychologist_name")
    private String psychologistName;

    @Column(name = "max_capacity")
    private Integer maxCapacity;

    @Column(name = "requires_valid_membership")
    @Builder.Default
    private Boolean requiresValidMembership = false;

    @Column(name = "is_open_for_registration")
    @Builder.Default
    private Boolean isOpenForRegistration = false;

    @ElementCollection
    @CollectionTable(
            name = "session_animators",
            joinColumns = @JoinColumn(name = "session_id")
    )
    @Column(name = "animator_id", nullable = false)
    @Builder.Default
    private Set<Long> animatorIds = new HashSet<>();

    @OneToMany(mappedBy = "session")
    @Builder.Default
    private List<SessionAttendance> attendances = new ArrayList<>();
}
