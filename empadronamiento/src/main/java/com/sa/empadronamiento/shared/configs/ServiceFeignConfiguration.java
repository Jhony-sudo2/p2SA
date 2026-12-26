package com.sa.empadronamiento.shared.configs;

import com.sa.empadronamiento.shared.security.ServiceTokenIssuer;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;

/**
 * Se declara en cada cliente interno. No lleva @Configuration a propósito: así el token de servicio
 * no se envía a clientes externos.
 */
public class ServiceFeignConfiguration {
  @Bean
  RequestInterceptor serviceTokenInterceptor(ServiceTokenIssuer tokenIssuer) {
    return request -> request.header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenIssuer.issue());
  }
}
