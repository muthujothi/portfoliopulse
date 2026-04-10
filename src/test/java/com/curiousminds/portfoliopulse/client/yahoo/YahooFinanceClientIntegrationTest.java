package com.curiousminds.portfoliopulse.client.yahoo;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import com.curiousminds.portfoliopulse.model.domain.FetchResult;
import com.curiousminds.portfoliopulse.model.request.HoldingRequest;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
@SpringBootTest
@ActiveProfiles("test")
class YahooFinanceClientIntegrationTest {

    static WireMockServer wireMock;

    @Autowired YahooFinanceClient client;
    @Autowired StockProfileCache profileCache;
    @Autowired YahooSessionManager sessionManager;

    @BeforeAll
    static void startWireMock() {
        wireMock = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMock.start();
        WireMock.configureFor("localhost", wireMock.port());
    }

    @AfterAll
    static void stopWireMock() {
        wireMock.stop();
    }

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        // lazily evaluated after wireMock.start() sets the port
        registry.add("wiremock.server.port", () -> wireMock.port());
        registry.add("app.yahoo.base-url", () -> "http://localhost:" + wireMock.port());
    }

    @BeforeEach
    void reset() {
        wireMock.resetAll();
        profileCache.clear();
        sessionManager.invalidate();

        // Default crumb stub (used by session manager)
        stubFor(get(urlPathEqualTo("/v1/test/getcrumb"))
                .willReturn(aResponse().withStatus(200).withBody("abc123XYZvalidCrumb")));
    }

    // ── 1. Happy path: US stocks ──────────────────────────────────────────

    @Test
    void shouldFetchAndEnrichThreeUsStocks() throws Exception {
        stubQuote("/v7/finance/quote", readWiremockFile("quote-us-full.json"));
        stubSummary("AAPL", readWiremockFile("summary-full.json"));
        stubSummary("MSFT", readWiremockFile("summary-full.json"));
        stubSummary("GOOG", readWiremockFile("summary-full.json"));

        FetchResult result = client.fetchAll(List.of(
                new HoldingRequest("AAPL", 10),
                new HoldingRequest("MSFT", 5),
                new HoldingRequest("GOOG", 8)));

        assertThat(result.skippedHoldings()).isEmpty();
        assertThat(result.enrichedHoldings()).hasSize(3);

        EnrichedHolding aapl = findByTicker(result, "AAPL");
        assertThat(aapl.getCompanyName()).isEqualTo("Apple Inc.");
        assertThat(aapl.getSector()).isEqualTo("Technology");
        assertThat(aapl.getBeta()).isEqualTo(1.24);
        assertThat(aapl.isBetaIsFallback()).isFalse();
        assertThat(aapl.getMarketCapCategory()).isEqualTo("Large");
        assertThat(aapl.getCurrency()).isEqualTo("USD");
    }

    // ── 2. Happy path: India stocks ───────────────────────────────────────

    @Test
    void shouldFetchAndEnrichTwoIndiaStocks() throws Exception {
        stubQuote("/v7/finance/quote", readWiremockFile("quote-india-full.json"));
        stubSummary("RELIANCE.NS", readWiremockFile("summary-full.json"));
        stubSummary("TCS.NS", readWiremockFile("summary-full.json"));

        FetchResult result = client.fetchAll(List.of(
                new HoldingRequest("RELIANCE.NS", 50),
                new HoldingRequest("TCS.NS", 38)));

        assertThat(result.skippedHoldings()).isEmpty();
        assertThat(result.enrichedHoldings()).hasSize(2);

        EnrichedHolding reliance = findByTicker(result, "RELIANCE.NS");
        assertThat(reliance.getCurrency()).isEqualTo("INR");
        assertThat(reliance.getMarketCapCategory()).isEqualTo("Large");
    }

    // ── 3. Ticker not found in quote response ─────────────────────────────

    @Test
    void shouldSkipTickerNotFoundInQuoteResponse() throws Exception {
        stubQuote("/v7/finance/quote", readWiremockFile("quote-ticker-not-found.json"));

        FetchResult result = client.fetchAll(List.of(new HoldingRequest("NOTREAL", 10)));

        assertThat(result.enrichedHoldings()).isEmpty();
        assertThat(result.skippedHoldings()).hasSize(1);
        assertThat(result.skippedHoldings().get(0).ticker()).isEqualTo("NOTREAL");
        assertThat(result.skippedHoldings().get(0).reason()).containsIgnoringCase("not found");
    }

    // ── 4. 429 on summary — retried, then succeeds ────────────────────────

    @Test
    void shouldRetryAfter429OnSummaryAndSucceed() throws Exception {
        stubQuote("/v7/finance/quote", readWiremockFile("quote-us-full.json"));

        // First call returns 429, second succeeds
        stubFor(get(urlPathEqualTo("/v10/finance/quoteSummary/AAPL"))
                .inScenario("429-retry")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(429).withBody(readWiremockFile("summary-rate-limited.json")))
                .willSetStateTo("retried"));
        stubFor(get(urlPathEqualTo("/v10/finance/quoteSummary/AAPL"))
                .inScenario("429-retry")
                .whenScenarioStateIs("retried")
                .willReturn(aResponse().withStatus(200).withBody(readWiremockFile("summary-full.json"))));

        stubSummary("MSFT", readWiremockFile("summary-full.json"));
        stubSummary("GOOG", readWiremockFile("summary-full.json"));

        FetchResult result = client.fetchAll(List.of(new HoldingRequest("AAPL", 10)));

        assertThat(result.skippedHoldings()).isEmpty();
        assertThat(result.enrichedHoldings()).hasSize(1);
        assertThat(result.enrichedHoldings().get(0).getSector()).isEqualTo("Technology");
    }

    // ── 5. 401 on summary — session refreshed, then succeeds ─────────────

    @Test
    void shouldRefreshSessionAfter401AndRetry() throws Exception {
        stubQuote("/v7/finance/quote", readWiremockFile("quote-us-full.json"));

        stubFor(get(urlPathEqualTo("/v10/finance/quoteSummary/AAPL"))
                .inScenario("401-retry")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(401).withBody("Unauthorized"))
                .willSetStateTo("refreshed"));
        stubFor(get(urlPathEqualTo("/v10/finance/quoteSummary/AAPL"))
                .inScenario("401-retry")
                .whenScenarioStateIs("refreshed")
                .willReturn(aResponse().withStatus(200).withBody(readWiremockFile("summary-full.json"))));

        FetchResult result = client.fetchAll(List.of(new HoldingRequest("AAPL", 10)));

        assertThat(result.skippedHoldings()).isEmpty();
        assertThat(result.enrichedHoldings()).hasSize(1);
    }

    // ── 6. All tickers fail — all go to skipped ───────────────────────────

    @Test
    void shouldSkipAllTickersWhenAllSummaryCallsFail() throws Exception {
        stubQuote("/v7/finance/quote", readWiremockFile("quote-us-full.json"));

        // All summary calls return 500 (also covers the retry, which also fails)
        stubFor(get(urlPathMatching("/v10/finance/quoteSummary/.*"))
                .willReturn(aResponse().withStatus(500).withBody("Internal Server Error")));

        FetchResult result = client.fetchAll(List.of(
                new HoldingRequest("AAPL", 10),
                new HoldingRequest("MSFT", 5),
                new HoldingRequest("GOOG", 8)));

        assertThat(result.enrichedHoldings()).isEmpty();
        assertThat(result.skippedHoldings()).hasSize(3);
        assertThat(result.skippedHoldings())
                .allSatisfy(s -> assertThat(s.reason()).containsIgnoringCase("unavailable"));
    }

    // ── 7. Null beta in summary — betaIsFallback=true ─────────────────────

    @Test
    void shouldUseSectorAvgBetaWhenBetaIsNull() throws Exception {
        stubQuote("/v7/finance/quote", readWiremockFile("quote-us-full.json"));
        // summary-null-beta.json has sector=Technology, beta=null
        stubSummary("AAPL", readWiremockFile("summary-null-beta.json"));
        stubSummary("MSFT", readWiremockFile("summary-null-beta.json"));
        stubSummary("GOOG", readWiremockFile("summary-null-beta.json"));

        FetchResult result = client.fetchAll(List.of(new HoldingRequest("AAPL", 10)));

        assertThat(result.enrichedHoldings()).hasSize(1);
        EnrichedHolding aapl = result.enrichedHoldings().get(0);
        assertThat(aapl.isBetaIsFallback()).isTrue();
        assertThat(aapl.getBeta()).isEqualTo(1.20); // Technology sector avg
    }

    // ── 8. Null sector — retries once, marks Unknown if still null ─────────

    @Test
    void shouldMarkSectorAsUnknownWhenStillNullAfterRetry() throws Exception {
        stubQuote("/v7/finance/quote", readWiremockFile("quote-us-full.json"));
        // Both attempts return null sector
        stubFor(get(urlPathEqualTo("/v10/finance/quoteSummary/AAPL"))
                .willReturn(aResponse().withStatus(200).withBody(readWiremockFile("summary-null-sector.json"))));
        stubSummary("MSFT", readWiremockFile("summary-full.json"));
        stubSummary("GOOG", readWiremockFile("summary-full.json"));

        FetchResult result = client.fetchAll(List.of(new HoldingRequest("AAPL", 10)));

        assertThat(result.enrichedHoldings()).hasSize(1);
        EnrichedHolding aapl = result.enrichedHoldings().get(0);
        assertThat(aapl.getSector()).isEqualTo("Unknown");
        assertThat(aapl.isSectorIsUnknown()).isTrue();
    }

    // ── 9. Null marketCap — classified as Small cap ───────────────────────

    @Test
    void shouldClassifyNullMarketCapAsSmallCap() throws Exception {
        // quote-null-beta.json actually has marketCap: null for NEWCO
        stubQuote("/v7/finance/quote", readWiremockFile("quote-null-beta.json"));
        stubSummary("NEWCO", readWiremockFile("summary-full.json"));

        FetchResult result = client.fetchAll(List.of(new HoldingRequest("NEWCO", 100)));

        assertThat(result.enrichedHoldings()).hasSize(1);
        assertThat(result.enrichedHoldings().get(0).getMarketCapCategory()).isEqualTo("Small");
    }

    // ── 10. Profile cache hit — no second HTTP call to /v10/quoteSummary ──

    @Test
    void shouldNotFetchSummaryAgainWhenProfileIsInCache() throws Exception {
        stubQuote("/v7/finance/quote", readWiremockFile("quote-us-full.json"));
        stubSummary("AAPL", readWiremockFile("summary-full.json"));
        stubSummary("MSFT", readWiremockFile("summary-full.json"));
        stubSummary("GOOG", readWiremockFile("summary-full.json"));

        // First call — populates cache
        client.fetchAll(List.of(new HoldingRequest("AAPL", 10)));
        // Second call — should hit cache
        client.fetchAll(List.of(new HoldingRequest("AAPL", 5)));

        // /v10/quoteSummary/AAPL should only have been called once
        verify(1, getRequestedFor(urlPathEqualTo("/v10/finance/quoteSummary/AAPL")));
    }

    // ── helpers ───────────────────────────────────────────────────────────

    private void stubQuote(String urlPath, String body) {
        stubFor(get(urlPathEqualTo(urlPath))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));
    }

    private void stubSummary(String ticker, String body) {
        stubFor(get(urlPathEqualTo("/v10/finance/quoteSummary/" + ticker))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));
    }

    private EnrichedHolding findByTicker(FetchResult result, String ticker) {
        return result.enrichedHoldings().stream()
                .filter(h -> h.getTicker().equalsIgnoreCase(ticker))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Holding not found: " + ticker));
    }

    private String readWiremockFile(String filename) throws Exception {
        return Files.readString(
                Paths.get("src/test/resources/wiremock/" + filename));
    }
}
