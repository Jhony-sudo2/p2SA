package com.sa.empadronamiento.feat.consultsaga.web;

import java.util.List;

public record SagaPageResponse(List<SagaResponse> items, long total) {}
