package com.sa.elecciones.elections.infrastructure.persistence;

import com.sa.elecciones.elections.domain.SeatReservationState;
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
@Table(name = "seat_reservation")
@Getter
@Setter
@NoArgsConstructor
public class SeatReservationEntity {
  @Id
  @Column(name = "saga_id")
  private UUID sagaId;

  @Column(name = "electoral_table_id")
  private Long electoralTableId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private SeatReservationState state;

  @Column(name = "created_at", nullable = false)
  private OffsetDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;
}
