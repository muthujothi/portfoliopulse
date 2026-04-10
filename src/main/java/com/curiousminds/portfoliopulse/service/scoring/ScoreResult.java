package com.curiousminds.portfoliopulse.service.scoring;

public record ScoreResult(
    int score,
    String label,
    String recommendation
) {}
