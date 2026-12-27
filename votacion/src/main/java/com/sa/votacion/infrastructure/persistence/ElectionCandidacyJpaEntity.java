package com.sa.votacion.infrastructure.persistence;

import com.sa.votacion.domain.PublicOffice;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "election_candidacy")
@Getter
@Setter
@NoArgsConstructor
public class ElectionCandidacyJpaEntity {
  @Id
  private Long id;

  @Column(name = "election_id", nullable = false)
  private Long electionId;

  @Column(name = "party_code", nullable = false, length = 50)
  private String partyCode;

  @Column(name = "candidate_cui", nullable = false, length = 20)
  private String candidateCui;

  @Enumerated(EnumType.STRING)
  @Column(name = "public_office", nullable = false, length = 20)
  private PublicOffice publicOffice;

  @Column(name = "municipality_code", length = 10)
  private String municipalityCode;

  @Column(name = "department_code", length = 10)
  private String departmentCode;

  @Column(name = "photo_file_id", nullable = false)
  private String photoFileId;
}
