package com.curiousminds.portfoliopulse.client.yahoo.dto;

public record ProfileData(
    String sector,    // nullable
    String industry,  // nullable
    Double beta       // nullable
) {}
