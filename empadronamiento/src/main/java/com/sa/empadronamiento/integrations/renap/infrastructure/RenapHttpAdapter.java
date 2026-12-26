package com.sa.empadronamiento.integrations.renap.infrastructure;

import org.springframework.stereotype.Component;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

import org.springframework.http.HttpHeaders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.sa.empadronamiento.integrations.renap.api.Citizen;
import com.sa.empadronamiento.integrations.renap.api.IntegrationException;
import com.sa.empadronamiento.integrations.renap.api.IRenap;
import com.sa.empadronamiento.integrations.renap.infrastructure.client.RenapCitizenHttpClient;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

@Component
public class RenapHttpAdapter implements IRenap {

    private final RenapCitizenHttpClient citizenClient;
    private final RenapMapper mapper;

    public RenapHttpAdapter(
            RenapCitizenHttpClient citizenClient,
            RenapMapper mapper
    ) {

        this.citizenClient = citizenClient;
        this.mapper = mapper;
    }

    // ==========================================
    // CIUDADANOS
    // ==========================================

    @Override
    public Optional<Citizen> findCitizenByCui(
            String cui
    ) {

        return findOne(
                "consultar ciudadano",
                () -> citizenClient.findByCui(cui),
                mapper::toCitizen
        );
    }

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    private <S, T> Optional<T> findOne(
            String operation,
            Supplier<S> request,
            Function<S, T> mapperFunction
    ) {

        try {

            return Optional.ofNullable(request.get())
                    .map(mapperFunction);

        } catch (HttpClientErrorException.NotFound exception) {

            // Un 404 significa que el recurso no existe.
            return Optional.empty();

        } catch (RestClientResponseException exception) {
            throw responseFailure(operation, exception);
        } catch (RestClientException exception) {
            throw communicationFailure(operation, exception);
        }
    }

    private IntegrationException responseFailure(
            String operation,
            RestClientResponseException exception
    ) {
        HttpHeaders responseHeaders = exception.getResponseHeaders();
        String retryAfter = responseHeaders == null
                ? null
                : responseHeaders.getFirst(HttpHeaders.RETRY_AFTER);
        return new IntegrationException(
                "RENAP response failed while attempting to " + operation,
                exception,
                IntegrationException.FailureType.UPSTREAM_RESPONSE,
                exception.getStatusCode().value(),
                retryAfter
        );
    }

    private IntegrationException communicationFailure(
            String operation,
            RestClientException exception
    ) {
        boolean timeout = isTimeout(exception);
        String message = timeout
                ? "RENAP timed out while attempting to " + operation
                : "Could not communicate with RENAP while attempting to " + operation;
        IntegrationException.FailureType failureType = timeout
                ? IntegrationException.FailureType.TIMEOUT
                : IntegrationException.FailureType.CONNECTION_FAILURE;
        return new IntegrationException(message, exception, failureType, null, null);
    }

    private boolean isTimeout(Throwable exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof HttpTimeoutException || cause instanceof SocketTimeoutException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
