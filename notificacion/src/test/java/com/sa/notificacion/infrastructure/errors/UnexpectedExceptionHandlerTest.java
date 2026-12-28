package com.sa.notificacion.infrastructure.errors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sa.notificacion.features.querynotificationlog.application.QueryNotificationLogUseCase;
import com.sa.notificacion.features.querynotificationlog.web.QueryNotificationLogEndpoint;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class UnexpectedExceptionHandlerTest {
  private final QueryNotificationLogUseCase useCase = mock(QueryNotificationLogUseCase.class);
  private final MockMvc mockMvc = MockMvcBuilders
      .standaloneSetup(new QueryNotificationLogEndpoint(useCase))
      .setControllerAdvice(new UnexpectedExceptionHandler())
      .build();

  @Test
  void anInvalidRequestAnswers400WithItsReason() throws Exception {
    when(useCase.execute(any())).thenThrow(new IllegalArgumentException("Page size must be between 1 and 100"));
    mockMvc.perform(get("/v1/notifications").param("size", "500"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Page size must be between 1 and 100"));
  }

  @Test
  void anUnknownStatusFilterAnswers400() throws Exception {
    mockMvc.perform(get("/v1/notifications").param("status", "OTRO"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void anUnexpectedErrorAnswers500WithoutInternalDetails() throws Exception {
    when(useCase.execute(any())).thenThrow(new IllegalStateException("jdbc:postgresql://secret"));
    mockMvc.perform(get("/v1/notifications"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.detail").value("Error interno al procesar la solicitud."));
  }
}
