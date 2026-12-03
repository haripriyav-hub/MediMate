package com.medimate.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity @Table(name = "reminder_logs")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class ReminderLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Schedule schedule;

    @Column(name = "sent_at")
    @Builder.Default
    private LocalDateTime sentAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Status status = Status.SENT;

    @Column(length = 20)
    @Builder.Default
    private String channel = "PUSH";

    @Column(name = "error_message", length = 255)
    private String errorMessage;

    public enum Status { SENT, FAILED }
}
