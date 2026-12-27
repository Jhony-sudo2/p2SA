package com.sa.votacion.application.service;

import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.domain.PublicOffice;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Departamento de cada municipio de la elección. Sale de las alcaldías aprobadas: el monolito exige
 * una por cada municipio con centros de votación para programar la elección.
 */
public final class MunicipalityDepartments {
  private MunicipalityDepartments() {}

  public static Map<String, String> from(List<CandidacyData> candidacies) {
    Map<String, String> departmentsByMunicipality = new TreeMap<>();
    for (CandidacyData candidacy : candidacies) {
      if (candidacy.publicOffice() == PublicOffice.ALCALDIA) {
        departmentsByMunicipality.put(candidacy.municipalityCode(), candidacy.departmentCode());
      }
    }
    return departmentsByMunicipality;
  }
}
