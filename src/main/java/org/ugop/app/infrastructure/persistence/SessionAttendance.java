package org.ugop.app.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "session_attendances")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SessionAttendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ActivitySession session;

    @Column(name = "child_id", nullable = false)
    private Long childId;

    @Column(name = "is_present")
    @Builder.Default
    private Boolean isPresent = false;

    @Column(name = "recorded_at")
    private LocalDateTime recordedAt;
}
