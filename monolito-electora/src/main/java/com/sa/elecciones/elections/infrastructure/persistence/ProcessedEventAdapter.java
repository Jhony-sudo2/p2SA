package com.sa.elecciones.elections.infrastructure.persistence;

import com.sa.elecciones.elections.application.port.out.IProcessedEventRepository;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ProcessedEventAdapter implements IProcessedEventRepository {
  private final JdbcClient jdbcClient;

  public ProcessedEventAdapter(JdbcClient jdbcClient) {
    this.jdbcClient = jdbcClient;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public boolean registerIfNew(UUID eventId) {
    int insertedRows = jdbcClient
        .sql("INSERT INTO elections.processed_event (event_id) VALUES (:eventId) ON CONFLICT DO NOTHING")
        .param("eventId", eventId)
        .update();
    return insertedRows == 1;
  }
}
