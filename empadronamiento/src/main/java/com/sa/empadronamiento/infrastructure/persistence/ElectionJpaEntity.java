package com.sa.empadronamiento.infrastructure.persistence;

import com.sa.empadronamiento.domain.ElectionState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "election")
@Getter
@Setter
@NoArgsConstructor
public class ElectionJpaEntity {
  /** Identificador asignado por el monolito; no se genera aquí. */
  @Id
  private Long id;

  @Column(nullable = false, unique = true, length = 50)
  private String code;

  @Column(nullable = false, length = 150)
  private String name;

  @Column(name = "voter_registration_deadline", nullable = false)
  private OffsetDateTime voterRegistrationDeadline;

  @Column(name = "start_date", nullable = false)
  private OffsetDateTime startDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private ElectionState state;
}
