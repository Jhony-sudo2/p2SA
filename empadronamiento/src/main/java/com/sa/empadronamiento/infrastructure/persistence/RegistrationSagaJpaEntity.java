package com.sa.empadronamiento.infrastructure.persistence;

import com.sa.empadronamiento.domain.SagaState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "registration_saga")
@Getter
@Setter
@NoArgsConstructor
public class RegistrationSagaJpaEntity {
  @Id
  private UUID id;

  @Column(name = "election_id", nullable = false)
  private Long electionId;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private SagaState state;

  @Column(name = "seat_requested", nullable = false)
  private boolean seatRequested;

  @Column(name = "electoral_table_id")
  private Long electoralTableId;

  @Column(name = "failure_reason", length = 300)
  private String failureReason;

  @Column(name = "release_attempts", nullable = false)
  private int releaseAttempts;

  @Column(name = "created_at", nullable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;
}
