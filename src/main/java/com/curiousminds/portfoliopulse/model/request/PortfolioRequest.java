package com.curiousminds.portfoliopulse.model.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public class PortfolioRequest {

    @NotEmpty(message = "Holdings must not be empty")
    @Valid
    private List<HoldingRequest> holdings;

    public PortfolioRequest() {}

    public PortfolioRequest(List<HoldingRequest> holdings) {
        this.holdings = holdings;
    }

    public List<HoldingRequest> getHoldings() { return holdings; }
    public void setHoldings(List<HoldingRequest> holdings) { this.holdings = holdings; }
}
