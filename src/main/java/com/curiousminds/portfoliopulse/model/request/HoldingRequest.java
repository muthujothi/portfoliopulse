package com.curiousminds.portfoliopulse.model.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class HoldingRequest {

    @NotBlank(message = "Ticker must not be blank")
    private String ticker;

    @Min(value = 1, message = "Units must be at least 1")
    private int units;

    public HoldingRequest() {}

    public HoldingRequest(String ticker, int units) {
        this.ticker = ticker.trim().toUpperCase();
        this.units = units;
    }

    public String getTicker() { return ticker; }
    public void setTicker(String ticker) { this.ticker = ticker == null ? null : ticker.trim().toUpperCase(); }

    public int getUnits() { return units; }
    public void setUnits(int units) { this.units = units; }
}
