package com.sa.empadronamiento.infrastructure.persistence;

import com.sa.empadronamiento.application.model.RegisterElectoralData;
import com.sa.empadronamiento.application.port.out.IRegistrationQueryRepository;
import com.sa.empadronamiento.feat.consultpadron.application.RegisteredVotersData;
import com.sa.empadronamiento.feat.consultpadron.application.port.out.IRegisteredVotersRepository;
import com.sa.empadronamiento.feat.registerelectoral.application.error.AlreadyRegisteredForElectionException;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IRegisterElectoralRepository;
import com.sa.empadronamiento.feat.consultelectoralroll.application.port.out.IConsultElectoralRollRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ElectoralRegistrationAdapter
    implements IRegisterElectoralRepository, IRegistrationQueryRepository,
    IConsultElectoralRollRepository, IRegisteredVotersRepository {
  private final ElectoralRegistrationJpaRepository registrations;

  public ElectoralRegistrationAdapter(
      ElectoralRegistrationJpaRepository registrations) {
    this.registrations = registrations;
  }

  @Override
  @Transactional(readOnly = true)
  public boolean existsByElectionIdAndUserId(Long electionId, Long userId) {
    return registrations.existsByElectionIdAndUserId(electionId, userId);
  }

  @Override
  @Transactional(readOnly = true)
  public java.util.Optional<RegisterElectoralData> findByElectionIdAndUserId(
      Long electionId, Long userId) {
    return registrations.findByElectionIdAndUserId(electionId, userId).map(this::toData);
  }

  @Override
  @Transactional(readOnly = true)
  public List<RegisterElectoralData> findRegistrationsByElectionId(Long electionId) {
    return registrations.findByElectionId(electionId).stream().map(this::toData).toList();
  }

  @Override
  @Transactional
  public RegisterElectoralData save(RegisterElectoralData registerElectoralData) {
    ElectoralRegistrationJpaEntity entity = toEntity(registerElectoralData);
    try {
      return toData(registrations.saveAndFlush(entity));
    } catch (DataIntegrityViolationException exception) {
      if (Constraints.violated(exception, "uq_registration_election_user")) {
        throw new AlreadyRegisteredForElectionException(entity.getElectionId(), entity.getUserId());
      }
      throw exception;
    }
  }

  @Override
  @Transactional(readOnly = true)
  public List<RegisteredVotersData> countByMunicipality(Long electionId) {
    return registrations.countByMunicipality(electionId).stream()
        .map(row -> new RegisteredVotersData(
            row.getDepartmentCode(), row.getMunicipalityCode(), row.getRegisteredVoters()))
        .toList();
  }

  private ElectoralRegistrationJpaEntity toEntity(RegisterElectoralData data) {
    ElectoralRegistrationJpaEntity entity = new ElectoralRegistrationJpaEntity();
    entity.setId(data.id());
    entity.setElectionId(data.electionId());
    entity.setUserId(data.userId());
    entity.setElectoralTableId(data.electoralTableId());
    entity.setDepartmentCode(data.departmentCode());
    entity.setMunicipalityCode(data.municipalityCode());
    entity.setEnabledAtRegistration(data.enabledAtRegistration());
    entity.setRegisteredAt(data.registeredAt());
    return entity;
  }

  private RegisterElectoralData toData(ElectoralRegistrationJpaEntity entity) {
    return new RegisterElectoralData(
        entity.getId(),
        entity.getElectionId(),
        entity.getUserId(),
        entity.getElectoralTableId(),
        entity.getDepartmentCode(),
        entity.getMunicipalityCode(),
        entity.isEnabledAtRegistration(),
        entity.getRegisteredAt());
  }
}
