package com.curiousminds.portfoliopulse.client.yahoo.dto;

import java.math.BigDecimal;

public record QuoteData(
    String symbol,
    String shortName,
    BigDecimal price,
    String currency,
    BigDecimal marketCap   // nullable
) {}
