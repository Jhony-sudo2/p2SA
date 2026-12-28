package com.sa.empadronamiento.infrastructure.errors;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

class SecurityProblemFilterTest {
  private final SecurityProblemFilter filter = new SecurityProblemFilter(JsonMapper.builder()
      .addMixIn(ProblemDetail.class, ProblemDetailJacksonMixin.class)
      .build());

  @Test
  void replacesTheBodyOfAnUnauthorizedResponse() throws Exception {
    MockHttpServletResponse response = filter((request, current) -> {
      HttpServletResponse http = (HttpServletResponse) current;
      http.setStatus(401);
      http.setContentType("application/json");
      http.getWriter().write("{\"code\":\"AUTH_UNAUTHORIZED\"}");
    });

    assertThat(response.getStatus()).isEqualTo(401);
    assertThat(response.getContentType()).isEqualTo("application/problem+json");
    assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("Bearer");
    assertThat(response.getContentAsString())
        .contains("\"status\":401", "\"title\":\"Unauthorized\"", "\"instance\":\"/v1/example\"")
        .doesNotContain("AUTH_UNAUTHORIZED");
  }

  @Test
  void givesABodyToAForbiddenResponseSentAsAnError() throws Exception {
    MockHttpServletResponse response = filter((request, current) ->
        ((HttpServletResponse) current).sendError(403, "Access Denied"));

    assertThat(response.getStatus()).isEqualTo(403);
    assertThat(response.getContentType()).isEqualTo("application/problem+json");
    assertThat(response.getContentAsString()).contains("\"detail\":\"Access denied\"");
  }

  @Test
  void keepsAProblemThatAlreadyHasItsReason() throws Exception {
    MockHttpServletResponse response = filter((request, current) -> {
      HttpServletResponse http = (HttpServletResponse) current;
      http.setStatus(403);
      http.setContentType("application/problem+json");
      http.getWriter().write("{\"detail\":\"A user token is required\"}");
    });

    assertThat(response.getContentAsString()).isEqualTo("{\"detail\":\"A user token is required\"}");
  }

  @Test
  void doesNotChangeOtherResponses() throws Exception {
    MockHttpServletResponse response = filter((request, current) -> {
      current.setContentType("application/json");
      current.getWriter().write("{\"id\":1}");
    });

    assertThat(response.getStatus()).isEqualTo(200);
    assertThat(response.getContentAsString()).isEqualTo("{\"id\":1}");
  }

  private MockHttpServletResponse filter(FilterChain chain) throws Exception {
    MockHttpServletResponse response = new MockHttpServletResponse();
    filter.doFilter(new MockHttpServletRequest("GET", "/v1/example"), response, chain);
    return response;
  }
}
