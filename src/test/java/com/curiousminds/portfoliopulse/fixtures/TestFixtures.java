package com.curiousminds.portfoliopulse.fixtures;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import com.curiousminds.portfoliopulse.model.domain.FetchResult;
import com.curiousminds.portfoliopulse.model.request.HoldingRequest;
import com.curiousminds.portfoliopulse.model.request.PortfolioRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class TestFixtures {

    // -- Individual EnrichedHoldings --

    public static EnrichedHolding aaplHolding() {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker("AAPL");
        h.setCompanyName("Apple Inc.");
        h.setSector("Technology");
        h.setMarketCapCategory("Large");
        h.setPrice(new BigDecimal("175.50"));
        h.setCurrency("USD");
        h.setUnits(10);
        h.setValue(new BigDecimal("1755.00"));
        h.setWeight(new BigDecimal("0.333333"));
        h.setBeta(1.24);
        h.setBetaIsFallback(false);
        h.setSectorIsUnknown(false);
        return h;
    }

    public static EnrichedHolding msftHolding() {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker("MSFT");
        h.setCompanyName("Microsoft Corporation");
        h.setSector("Technology");
        h.setMarketCapCategory("Large");
        h.setPrice(new BigDecimal("420.00"));
        h.setCurrency("USD");
        h.setUnits(5);
        h.setValue(new BigDecimal("2100.00"));
        h.setWeight(new BigDecimal("0.400000"));
        h.setBeta(0.90);
        h.setBetaIsFallback(false);
        h.setSectorIsUnknown(false);
        return h;
    }

    public static EnrichedHolding googHolding() {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker("GOOG");
        h.setCompanyName("Alphabet Inc.");
        h.setSector("Communication Services");
        h.setMarketCapCategory("Large");
        h.setPrice(new BigDecimal("175.00"));
        h.setCurrency("USD");
        h.setUnits(8);
        h.setValue(new BigDecimal("1400.00"));
        h.setWeight(new BigDecimal("0.266667"));
        h.setBeta(1.05);
        h.setBetaIsFallback(false);
        h.setSectorIsUnknown(false);
        return h;
    }

    public static EnrichedHolding jpmorganHolding() {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker("JPM");
        h.setCompanyName("JPMorgan Chase & Co.");
        h.setSector("Financials");
        h.setMarketCapCategory("Large");
        h.setPrice(new BigDecimal("200.00"));
        h.setCurrency("USD");
        h.setUnits(5);
        h.setValue(new BigDecimal("1000.00"));
        h.setWeight(new BigDecimal("0.200000"));
        h.setBeta(1.10);
        h.setBetaIsFallback(false);
        h.setSectorIsUnknown(false);
        return h;
    }

    public static EnrichedHolding jnjHolding() {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker("JNJ");
        h.setCompanyName("Johnson & Johnson");
        h.setSector("Healthcare");
        h.setMarketCapCategory("Large");
        h.setPrice(new BigDecimal("150.00"));
        h.setCurrency("USD");
        h.setUnits(5);
        h.setValue(new BigDecimal("750.00"));
        h.setWeight(new BigDecimal("0.150000"));
        h.setBeta(0.55);
        h.setBetaIsFallback(false);
        h.setSectorIsUnknown(false);
        return h;
    }

    public static EnrichedHolding relianceHolding() {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker("RELIANCE.NS");
        h.setCompanyName("Reliance Industries Limited");
        h.setSector("Energy");
        h.setMarketCapCategory("Large");
        h.setPrice(new BigDecimal("2900.00"));
        h.setCurrency("INR");
        h.setUnits(50);
        h.setValue(new BigDecimal("145000.00"));
        h.setWeight(new BigDecimal("0.500000"));
        h.setBeta(0.80);
        h.setBetaIsFallback(false);
        h.setSectorIsUnknown(false);
        return h;
    }

    public static EnrichedHolding tcsHolding() {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker("TCS.NS");
        h.setCompanyName("Tata Consultancy Services");
        h.setSector("Technology");
        h.setMarketCapCategory("Large");
        h.setPrice(new BigDecimal("3800.00"));
        h.setCurrency("INR");
        h.setUnits(38);
        h.setValue(new BigDecimal("144400.00"));
        h.setWeight(new BigDecimal("0.500000"));
        h.setBeta(0.72);
        h.setBetaIsFallback(false);
        h.setSectorIsUnknown(false);
        return h;
    }

    public static EnrichedHolding holdingWithNullBeta(String ticker, String sector) {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker(ticker);
        h.setCompanyName("Unknown Company");
        h.setSector(sector);
        h.setMarketCapCategory("Small");
        h.setPrice(new BigDecimal("10.00"));
        h.setCurrency("USD");
        h.setUnits(100);
        h.setValue(new BigDecimal("1000.00"));
        h.setWeight(new BigDecimal("1.000000"));
        h.setBeta(1.20);  // sector avg fallback for Technology
        h.setBetaIsFallback(true);
        h.setSectorIsUnknown(false);
        return h;
    }

    public static EnrichedHolding holdingWithUnknownSector(String ticker) {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker(ticker);
        h.setCompanyName("Some Company");
        h.setSector("Unknown");
        h.setMarketCapCategory("Mid");
        h.setPrice(new BigDecimal("50.00"));
        h.setCurrency("USD");
        h.setUnits(20);
        h.setValue(new BigDecimal("1000.00"));
        h.setWeight(new BigDecimal("1.000000"));
        h.setBeta(1.0);
        h.setBetaIsFallback(true);
        h.setSectorIsUnknown(true);
        return h;
    }

    // -- Portfolio collections --

    /** 3 US stocks across 2 sectors (Tech heavy), different market caps */
    public static List<EnrichedHolding> concentratedTechPortfolio() {
        List<EnrichedHolding> holdings = new ArrayList<>();
        holdings.add(aaplHolding());
        holdings.add(msftHolding());
        holdings.add(googHolding());
        normalizeWeights(holdings);
        return holdings;
    }

    /** 5 US stocks across 5 different sectors */
    public static List<EnrichedHolding> diversifiedUsPortfolio() {
        List<EnrichedHolding> holdings = new ArrayList<>();

        EnrichedHolding aapl = aaplHolding();
        aapl.setUnits(10);
        aapl.setValue(new BigDecimal("1755.00"));

        EnrichedHolding jpm = jpmorganHolding();
        jpm.setUnits(5);
        jpm.setValue(new BigDecimal("1000.00"));

        EnrichedHolding jnj = jnjHolding();
        jnj.setUnits(5);
        jnj.setValue(new BigDecimal("750.00"));

        EnrichedHolding goog = googHolding();
        goog.setUnits(5);
        goog.setValue(new BigDecimal("875.00"));

        // Add an energy stock
        EnrichedHolding energy = new EnrichedHolding();
        energy.setTicker("XOM");
        energy.setCompanyName("Exxon Mobil");
        energy.setSector("Energy");
        energy.setMarketCapCategory("Large");
        energy.setPrice(new BigDecimal("120.00"));
        energy.setCurrency("USD");
        energy.setUnits(5);
        energy.setValue(new BigDecimal("600.00"));
        energy.setBeta(0.85);

        holdings.add(aapl);
        holdings.add(jpm);
        holdings.add(jnj);
        holdings.add(goog);
        holdings.add(energy);
        normalizeWeights(holdings);
        return holdings;
    }

    /** Single stock portfolio -- maximum concentration risk */
    public static List<EnrichedHolding> singleStockPortfolio() {
        EnrichedHolding h = aaplHolding();
        h.setWeight(BigDecimal.ONE);
        return List.of(h);
    }

    /** India portfolio with 2 NSE stocks */
    public static List<EnrichedHolding> indiaPortfolio() {
        List<EnrichedHolding> holdings = new ArrayList<>();
        holdings.add(relianceHolding());
        holdings.add(tcsHolding());
        normalizeWeights(holdings);
        return holdings;
    }

    /** 10 equal-weight stocks across 10 different sectors -- maximum diversity */
    public static List<EnrichedHolding> maximumlyDiversifiedPortfolio() {
        String[] sectors = {
            "Technology", "Healthcare", "Financials", "Consumer Discretionary",
            "Consumer Staples", "Energy", "Industrials", "Materials", "Real Estate", "Utilities"
        };
        String[] caps = {"Large", "Large", "Large", "Mid", "Mid", "Large", "Mid", "Small", "Mid", "Large"};
        double[] betas = {1.20, 0.95, 1.10, 1.15, 0.65, 0.90, 1.05, 1.00, 0.80, 0.45};

        List<EnrichedHolding> holdings = new ArrayList<>();
        BigDecimal price = new BigDecimal("100.00");
        BigDecimal value = new BigDecimal("1000.00");
        BigDecimal weight = new BigDecimal("0.100000");

        for (int i = 0; i < sectors.length; i++) {
            EnrichedHolding h = new EnrichedHolding();
            h.setTicker("TICK" + i);
            h.setCompanyName("Company " + i);
            h.setSector(sectors[i]);
            h.setMarketCapCategory(caps[i]);
            h.setPrice(price);
            h.setCurrency("USD");
            h.setUnits(10);
            h.setValue(value);
            h.setWeight(weight);
            h.setBeta(betas[i]);
            holdings.add(h);
        }
        return holdings;
    }

    // -- Request objects --

    public static PortfolioRequest validUsPortfolioRequest() {
        return new PortfolioRequest(List.of(
            new HoldingRequest("AAPL", 10),
            new HoldingRequest("MSFT", 5),
            new HoldingRequest("GOOG", 8)
        ));
    }

    public static PortfolioRequest validIndiaPortfolioRequest() {
        return new PortfolioRequest(List.of(
            new HoldingRequest("RELIANCE.NS", 50),
            new HoldingRequest("TCS.NS", 38)
        ));
    }

    public static PortfolioRequest mixedMarketPortfolioRequest() {
        return new PortfolioRequest(List.of(
            new HoldingRequest("AAPL", 10),
            new HoldingRequest("TCS.NS", 20)
        ));
    }

    // -- FetchResult helpers --

    public static FetchResult successfulFetchResult(List<EnrichedHolding> holdings) {
        return new FetchResult(holdings, List.of());
    }

    // -- Benchmark sector weight maps --

    public static java.util.Map<String, Double> sp500SectorWeights() {
        return java.util.Map.ofEntries(
            java.util.Map.entry("Technology", 0.2985),
            java.util.Map.entry("Financials", 0.1315),
            java.util.Map.entry("Healthcare", 0.1168),
            java.util.Map.entry("Consumer Discretionary", 0.1023),
            java.util.Map.entry("Communication Services", 0.0887),
            java.util.Map.entry("Industrials", 0.0842),
            java.util.Map.entry("Consumer Staples", 0.0598),
            java.util.Map.entry("Energy", 0.0381),
            java.util.Map.entry("Real Estate", 0.0224),
            java.util.Map.entry("Materials", 0.0218),
            java.util.Map.entry("Utilities", 0.0221)
        );
    }

    public static java.util.Map<String, Double> nifty50SectorWeights() {
        return java.util.Map.ofEntries(
            java.util.Map.entry("Financials", 0.3598),
            java.util.Map.entry("Technology", 0.1398),
            java.util.Map.entry("Energy", 0.1087),
            java.util.Map.entry("Consumer Discretionary", 0.0898),
            java.util.Map.entry("Materials", 0.0798),
            java.util.Map.entry("Healthcare", 0.0698),
            java.util.Map.entry("Consumer Staples", 0.0598),
            java.util.Map.entry("Industrials", 0.0398),
            java.util.Map.entry("Communication Services", 0.0298),
            java.util.Map.entry("Utilities", 0.0198),
            java.util.Map.entry("Real Estate", 0.0031)
        );
    }

    // -- Utility --

    private static void normalizeWeights(List<EnrichedHolding> holdings) {
        BigDecimal total = holdings.stream()
            .map(EnrichedHolding::getValue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        for (EnrichedHolding h : holdings) {
            h.setWeight(h.getValue().divide(total, 6, RoundingMode.HALF_UP));
        }
    }
}
