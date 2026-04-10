package com.curiousminds.portfoliopulse.model.domain;

public record SkippedHolding(
    String ticker,
    int units,
    String reason
) {}
