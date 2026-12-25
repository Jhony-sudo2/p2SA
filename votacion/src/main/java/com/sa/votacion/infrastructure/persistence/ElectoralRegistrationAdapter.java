package com.sa.votacion.infrastructure.persistence;

import com.sa.elecciones.elections.application.api.ElectionTableCapacityUnavailableException;
import com.sa.votacion.application.api.ElectoralTableCapacityUnavailableException;
import com.sa.votacion.application.model.RegisterElectoralData;
import com.sa.votacion.application.port.out.IRegistrationQueryRepository;
import com.sa.votacion.feat.registerelectoral.application.port.out.IRegisterElectoralRepository;
import com.sa.votacion.feat.consultelectoralroll.application.port.out.IConsultElectoralRollRepository;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ElectoralRegistrationAdapter
    implements IRegisterElectoralRepository, IRegistrationQueryRepository,
    IConsultElectoralRollRepository {
  private final ElectoralRegistrationJpaRepository registrations;
  private final ApplicationEventPublisher eventPublisher;

  public ElectoralRegistrationAdapter(
      ElectoralRegistrationJpaRepository registrations,
      ApplicationEventPublisher eventPublisher) {
    this.registrations = registrations;
    this.eventPublisher = eventPublisher;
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
    ElectoralRegistrationJpaEntity saved = registrations.saveAndFlush(entity);
    //CAMBIAR LOGICA AQUI NO VA EL EVENTO
    return toData(saved);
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
