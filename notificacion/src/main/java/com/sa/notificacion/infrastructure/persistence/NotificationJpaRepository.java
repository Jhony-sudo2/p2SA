package com.sa.notificacion.infrastructure.persistence;

import com.sa.notificacion.application.model.NotificationStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationJpaRepository extends JpaRepository<NotificationEntity, Long> {
  @Query("""
      SELECT notification
      FROM NotificationEntity notification
      WHERE (:status IS NULL OR notification.status = :status)
        AND (:recipientEmail IS NULL
             OR LOWER(notification.recipientEmail) = LOWER(CAST(:recipientEmail AS string)))
      """)
  Page<NotificationEntity> search(
      @Param("status") NotificationStatus status,
      @Param("recipientEmail") String recipientEmail,
      Pageable pageable);

  List<NotificationEntity> findByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
      NotificationStatus status, OffsetDateTime now, Limit limit);

  /** Devuelve 0 si el evento ya estaba registrado. */
  @Modifying
  @Query(
      value = "INSERT INTO processed_event (event_id, processed_at) "
          + "VALUES (:eventId, CURRENT_TIMESTAMP) ON CONFLICT (event_id) DO NOTHING",
      nativeQuery = true)
  int registerEvent(@Param("eventId") UUID eventId);
}
