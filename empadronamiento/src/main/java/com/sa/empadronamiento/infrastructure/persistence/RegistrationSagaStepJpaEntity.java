package com.sa.empadronamiento.infrastructure.persistence;

import com.sa.empadronamiento.domain.SagaStep;
import com.sa.empadronamiento.domain.SagaStepResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "registration_saga_step")
@Getter
@Setter
@NoArgsConstructor
public class RegistrationSagaStepJpaEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "saga_id", nullable = false)
  private UUID sagaId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private SagaStep step;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private SagaStepResult result;

  @Column(length = 300)
  private String detail;

  @Column(name = "occurred_at", nullable = false)
  private OffsetDateTime occurredAt;
}
