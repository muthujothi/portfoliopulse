package com.curiousminds.portfoliopulse.model.domain;

import java.math.BigDecimal;

public record SectorWeight(
    String sector,
    BigDecimal weight,
    BigDecimal value
) {}
