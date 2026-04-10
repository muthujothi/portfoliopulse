package com.curiousminds.portfoliopulse.model.response;

import com.curiousminds.portfoliopulse.model.domain.SkippedHolding;
import com.curiousminds.portfoliopulse.model.domain.SectorWeight;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class PortfolioAnalysisResponse {

    private String requestId;
    private BigDecimal totalValue;
    private String currency;
    private int overallScore;
    private String overallLabel;

    private List<HoldingResponse> holdings;
    private List<SkippedHolding> skippedHoldings;
    private List<String> warnings;

    private Map<String, SubScoreResponse> subScores;

    private List<SectorWeight> sectorAllocation;

    private BenchmarkComparisonResponse benchmarkComparison;

    // Getters and setters
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public BigDecimal getTotalValue() { return totalValue; }
    public void setTotalValue(BigDecimal totalValue) { this.totalValue = totalValue; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public int getOverallScore() { return overallScore; }
    public void setOverallScore(int overallScore) { this.overallScore = overallScore; }
    public String getOverallLabel() { return overallLabel; }
    public void setOverallLabel(String overallLabel) { this.overallLabel = overallLabel; }
    public List<HoldingResponse> getHoldings() { return holdings; }
    public void setHoldings(List<HoldingResponse> holdings) { this.holdings = holdings; }
    public List<SkippedHolding> getSkippedHoldings() { return skippedHoldings; }
    public void setSkippedHoldings(List<SkippedHolding> skippedHoldings) { this.skippedHoldings = skippedHoldings; }
    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings; }
    public Map<String, SubScoreResponse> getSubScores() { return subScores; }
    public void setSubScores(Map<String, SubScoreResponse> subScores) { this.subScores = subScores; }
    public List<SectorWeight> getSectorAllocation() { return sectorAllocation; }
    public void setSectorAllocation(List<SectorWeight> sectorAllocation) { this.sectorAllocation = sectorAllocation; }
    public BenchmarkComparisonResponse getBenchmarkComparison() { return benchmarkComparison; }
    public void setBenchmarkComparison(BenchmarkComparisonResponse benchmarkComparison) { this.benchmarkComparison = benchmarkComparison; }
}
