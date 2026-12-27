package com.sa.notificacion.infrastructure.persistence;

import com.sa.notificacion.application.model.NewNotificationData;
import com.sa.notificacion.application.model.NotificationContent;
import com.sa.notificacion.application.model.NotificationLogPage;
import com.sa.notificacion.application.model.NotificationRecordData;
import com.sa.notificacion.application.model.NotificationStatus;
import com.sa.notificacion.application.port.out.INotificationRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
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
  public Optional<NotificationRecordData> createPending(NewNotificationData notification) {
    if (repository.registerEvent(notification.eventId()) == 0) {
      return Optional.empty();
    }
    NotificationEntity entity = new NotificationEntity();
    entity.setRecipientUserId(notification.recipientUserId());
    entity.setRecipientEmail(notification.recipientEmail());
    entity.setRelatedType(notification.relatedType());
    entity.setRelatedId(notification.relatedId());
    entity.setTemplate(notification.template());
    entity.setSubject(notification.content().subject());
    entity.setBody(notification.content().body());
    entity.setStatus(NotificationStatus.PENDIENTE);
    entity.setAttempts(0);
    entity.setCreatedAt(OffsetDateTime.now(ZoneOffset.UTC));
    entity.setNextAttemptAt(notification.nextAttemptAt());
    return Optional.of(toData(repository.saveAndFlush(entity)));
  }

  @Override
  @Transactional(readOnly = true)
  public List<NotificationRecordData> findPendingToRetry(OffsetDateTime now, int limit) {
    return repository.findByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            NotificationStatus.PENDIENTE, now, Limit.of(limit))
        .stream()
        .map(this::toData)
        .toList();
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public NotificationRecordData recordAttempt(
      Long notificationId,
      NotificationStatus status,
      int attempts,
      OffsetDateTime attemptedAt,
      OffsetDateTime nextAttemptAt,
      String failureSummary) {
    NotificationEntity entity = repository.findById(notificationId)
        .orElseThrow(() -> new IllegalStateException("Notification record was not found"));
    entity.setStatus(status);
    entity.setAttempts(attempts);
    entity.setLastAttemptAt(attemptedAt);
    entity.setNextAttemptAt(nextAttemptAt);
    entity.setFailureSummary(failureSummary);
    return toData(repository.saveAndFlush(entity));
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
