package com.curiousminds.portfoliopulse.model.domain;

import java.math.BigDecimal;

public class EnrichedHolding {

    private String ticker;
    private String companyName;
    private String sector;
    private String marketCapCategory;   // "Large", "Mid", "Small"
    private BigDecimal price;
    private String currency;
    private int units;
    private BigDecimal value;           // price x units
    private BigDecimal weight;          // set during normalization
    private double beta;
    private boolean betaIsFallback;
    private boolean sectorIsUnknown;

    public EnrichedHolding() {}

    // Getters and setters
    public String getTicker() { return ticker; }
    public void setTicker(String ticker) { this.ticker = ticker; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }

    public String getMarketCapCategory() { return marketCapCategory; }
    public void setMarketCapCategory(String marketCapCategory) { this.marketCapCategory = marketCapCategory; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public int getUnits() { return units; }
    public void setUnits(int units) { this.units = units; }

    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }

    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }

    public double getBeta() { return beta; }
    public void setBeta(double beta) { this.beta = beta; }

    public boolean isBetaIsFallback() { return betaIsFallback; }
    public void setBetaIsFallback(boolean betaIsFallback) { this.betaIsFallback = betaIsFallback; }

    public boolean isSectorIsUnknown() { return sectorIsUnknown; }
    public void setSectorIsUnknown(boolean sectorIsUnknown) { this.sectorIsUnknown = sectorIsUnknown; }
}
