package com.sa.votacion.feat.consultfinalresults.application.port.out;

import com.sa.votacion.application.model.PublishedElectionResultsData;

public interface IFinalResultsPdfRenderer {
  byte[] render(PublishedElectionResultsData results);
}
