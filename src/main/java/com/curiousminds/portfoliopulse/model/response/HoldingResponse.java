package com.curiousminds.portfoliopulse.model.response;

import java.math.BigDecimal;

public class HoldingResponse {
    private String ticker;
    private String companyName;
    private String sector;
    private String marketCapCategory;
    private BigDecimal price;
    private String currency;
    private int units;
    private BigDecimal value;
    private BigDecimal weight;
    private double beta;
    private boolean betaIsFallback;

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
}
