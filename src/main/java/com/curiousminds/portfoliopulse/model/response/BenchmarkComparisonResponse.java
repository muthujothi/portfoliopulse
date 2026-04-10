package com.curiousminds.portfoliopulse.model.response;

import java.util.Map;

public class BenchmarkComparisonResponse {
    private String benchmarkName;
    private Map<String, Double> userSectorWeights;
    private Map<String, Double> benchmarkSectorWeights;

    public String getBenchmarkName() { return benchmarkName; }
    public void setBenchmarkName(String benchmarkName) { this.benchmarkName = benchmarkName; }
    public Map<String, Double> getUserSectorWeights() { return userSectorWeights; }
    public void setUserSectorWeights(Map<String, Double> userSectorWeights) { this.userSectorWeights = userSectorWeights; }
    public Map<String, Double> getBenchmarkSectorWeights() { return benchmarkSectorWeights; }
    public void setBenchmarkSectorWeights(Map<String, Double> benchmarkSectorWeights) { this.benchmarkSectorWeights = benchmarkSectorWeights; }
}
