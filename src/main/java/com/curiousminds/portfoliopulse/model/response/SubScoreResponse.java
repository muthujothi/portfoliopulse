package com.curiousminds.portfoliopulse.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class SubScoreResponse {

    private int score;
    private String label;
    private String recommendation;

    // Extra fields for specific sub-scores (null if not applicable)
    private Double portfolioBeta;
    private String closestBenchmark;
    private Integer similarityPct;

    public SubScoreResponse() {}

    public static SubScoreResponse of(int score, String label, String recommendation) {
        SubScoreResponse r = new SubScoreResponse();
        r.score = score;
        r.label = label;
        r.recommendation = recommendation;
        return r;
    }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }

    public Double getPortfolioBeta() { return portfolioBeta; }
    public void setPortfolioBeta(Double portfolioBeta) { this.portfolioBeta = portfolioBeta; }

    public String getClosestBenchmark() { return closestBenchmark; }
    public void setClosestBenchmark(String closestBenchmark) { this.closestBenchmark = closestBenchmark; }

    public Integer getSimilarityPct() { return similarityPct; }
    public void setSimilarityPct(Integer similarityPct) { this.similarityPct = similarityPct; }
}
