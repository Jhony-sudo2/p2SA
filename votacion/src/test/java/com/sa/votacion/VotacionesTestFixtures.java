package com.sa.votacion;

import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.model.ElectionResultData;
import com.sa.votacion.application.model.ElectionResultDetailData;
import com.sa.votacion.application.model.RegisterElectoralData;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.domain.PublicOffice;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class VotacionesTestFixtures {
  public static final Long ELECTION_ID = 1L;
  public static final Long USER_ID = 7L;
  public static final Long TABLE_ID = 40L;
  public static final String DEPARTMENT_CODE = "01";
  public static final String MUNICIPALITY_CODE = "0101";
  public static final OffsetDateTime ELECTION_START =
      OffsetDateTime.parse("2027-06-01T06:00:00-06:00");
  public static final OffsetDateTime ELECTION_END =
      OffsetDateTime.parse("2027-06-01T18:00:00-06:00");
  public static final OffsetDateTime VOTE_DATE =
      OffsetDateTime.parse("2027-06-01T12:00:00-06:00");
  public static final OffsetDateTime REGISTERED_AT =
      OffsetDateTime.parse("2027-05-20T00:00:00-06:00");

  private VotacionesTestFixtures() {}

  public static ElectionData election(ElectionState state) {
    return new ElectionData(
        ELECTION_ID,
        "ELEC-2027",
        "Elecciones generales 2027",
        ELECTION_START,
        ELECTION_END,
        state);
  }

  public static RegisterElectoralData registration() {
    return registration(ELECTION_ID, USER_ID, TABLE_ID, DEPARTMENT_CODE, MUNICIPALITY_CODE);
  }

  public static RegisterElectoralData registration(
      Long electionId, Long userId, Long tableId, String departmentCode, String municipalityCode) {
    return new RegisterElectoralData(
        90L, electionId, userId, tableId, departmentCode, municipalityCode, true, REGISTERED_AT);
  }

  public static CandidacyData candidacy(Long id, PublicOffice office, String municipalityCode) {
    // Los dos primeros dígitos del municipio son los de su departamento.
    String departmentCode = municipalityCode == null ? null : municipalityCode.substring(0, 2);
    return new CandidacyData(
        id, ELECTION_ID, "PAR-001", "1234567890123", office, municipalityCode, departmentCode,
        "photo-" + id);
  }

  public static ElectionResultData result(
      PublicOffice office, String scope, String scopeCode, String publicationState) {
    return new ElectionResultData(
        101L, ELECTION_ID, office, scope, scopeCode, 1L, new BigDecimal("25.00"), 4L,
        publicationState, VOTE_DATE, null,
        List.of(new ElectionResultDetailData(201L, 3L, new BigDecimal("75.00"))));
  }
}
