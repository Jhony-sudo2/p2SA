package com.sa.notificacion.infrastructure.persistence;

import com.sa.notificacion.application.model.NotificationLogPage;
import com.sa.notificacion.application.model.NotificationRecordData;
import com.sa.notificacion.application.port.out.INotificationRepository;
import com.sa.notificacion.domain.Notification;
import com.sa.notificacion.domain.NotificationContent;
import com.sa.notificacion.domain.NotificationStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class NotificationPersistenceAdapter implements INotificationRepository {
  private final NotificationJpaRepository repository;

  public NotificationPersistenceAdapter(NotificationJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public Optional<Notification> createPending(UUID eventId, Notification notification) {
    if (repository.registerEvent(eventId) == 0) {
      return Optional.empty();
    }
    NotificationEntity entity = new NotificationEntity();
    entity.setRecipientUserId(notification.getRecipientUserId());
    entity.setRecipientEmail(notification.getRecipientEmail());
    entity.setRelatedType(notification.getRelatedType());
    entity.setRelatedId(notification.getRelatedId());
    entity.setTemplate(notification.getTemplate());
    entity.setSubject(notification.getContent().subject());
    entity.setBody(notification.getContent().body());
    entity.setStatus(notification.getStatus());
    entity.setAttempts(notification.getAttempts());
    entity.setCreatedAt(notification.getCreatedAt());
    entity.setNextAttemptAt(notification.getNextAttemptAt());
    return Optional.of(toDomain(repository.saveAndFlush(entity)));
  }

  @Override
  @Transactional(readOnly = true)
  public List<Notification> findPendingToRetry(OffsetDateTime now, int limit) {
    return repository.findByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            NotificationStatus.PENDIENTE, now, Limit.of(limit))
        .stream()
        .map(this::toDomain)
        .toList();
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void saveAttempt(Notification notification) {
    NotificationEntity entity = repository.findById(notification.getId())
        .orElseThrow(() -> new IllegalStateException("Notification record was not found"));
    entity.setStatus(notification.getStatus());
    entity.setAttempts(notification.getAttempts());
    entity.setLastAttemptAt(notification.getLastAttemptAt());
    entity.setNextAttemptAt(notification.getNextAttemptAt());
    entity.setFailureSummary(notification.getFailureSummary());
    repository.saveAndFlush(entity);
  }

  @Override
  @Transactional(readOnly = true)
  public NotificationLogPage search(
      NotificationStatus status, String recipientEmail, int page, int size) {
    PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
    Page<NotificationEntity> notifications = repository.search(status, recipientEmail, pageRequest);
    List<NotificationRecordData> content = notifications.getContent().stream()
        .map(this::toData)
        .toList();
    return new NotificationLogPage(content, page, size, notifications.getTotalElements());
  }

  private Notification toDomain(NotificationEntity entity) {
    return new Notification(
        entity.getId(),
        entity.getRecipientUserId(),
        entity.getRecipientEmail(),
        entity.getRelatedType(),
        entity.getRelatedId(),
        entity.getTemplate(),
        new NotificationContent(entity.getSubject(), entity.getBody()),
        entity.getStatus(),
        entity.getAttempts(),
        entity.getCreatedAt(),
        entity.getLastAttemptAt(),
        entity.getNextAttemptAt(),
        entity.getFailureSummary());
  }

  private NotificationRecordData toData(NotificationEntity entity) {
    return new NotificationRecordData(
        entity.getId(),
        entity.getRecipientUserId(),
        entity.getRecipientEmail(),
        entity.getRelatedType(),
        entity.getRelatedId(),
        entity.getTemplate(),
        new NotificationContent(entity.getSubject(), entity.getBody()),
        entity.getStatus(),
        entity.getAttempts(),
        entity.getCreatedAt(),
        entity.getLastAttemptAt(),
        entity.getFailureSummary());
  }
}
