package com.sa.empadronamiento.feat.consultsaga.application;

import com.sa.empadronamiento.domain.RegistrationSaga;
import java.util.List;

public record SagaPage(List<RegistrationSaga> items, long total) {}
