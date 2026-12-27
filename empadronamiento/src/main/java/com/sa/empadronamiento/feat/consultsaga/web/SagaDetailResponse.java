package com.sa.empadronamiento.feat.consultsaga.web;

import com.sa.empadronamiento.application.model.SagaStepData;
import java.util.List;

public record SagaDetailResponse(SagaResponse saga, List<SagaStepData> steps) {}
