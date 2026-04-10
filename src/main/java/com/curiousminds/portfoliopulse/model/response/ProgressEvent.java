package com.curiousminds.portfoliopulse.model.response;

public record ProgressEvent(
    String phase,       // VALIDATING, FETCHING, SCORING, COMPLETE
    int completed,
    int total,
    String message
) {}
