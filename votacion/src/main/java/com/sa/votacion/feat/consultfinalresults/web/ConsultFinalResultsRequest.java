package com.sa.votacion.feat.consultfinalresults.web;

public record ConsultFinalResultsRequest(
    Long electionId, String scope, String scopeCode, String format) {}
