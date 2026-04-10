package com.curiousminds.portfoliopulse.client.yahoo;

import com.curiousminds.portfoliopulse.client.yahoo.dto.ProfileData;
import com.curiousminds.portfoliopulse.client.yahoo.dto.QuoteData;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("unit")
class YahooResponseParserTest {

    private YahooResponseParser parser;

    @BeforeEach
    void setUp() {
        parser = new YahooResponseParser(new ObjectMapper());
    }

    // ── parseQuoteResponse ────────────────────────────────────────────────

    @Test
    void parseQuoteResponse_fullValidResponse_mapsAllFieldsCorrectly() throws IOException {
        String json = readWireMock("quote-us-full.json");

        List<QuoteData> results = parser.parseQuoteResponse(json);

        assertThat(results).hasSize(3);

        QuoteData aapl = results.stream().filter(q -> q.symbol().equals("AAPL")).findFirst().orElseThrow();
        assertThat(aapl.shortName()).isEqualTo("Apple Inc.");
        assertThat(aapl.price()).isEqualByComparingTo(new BigDecimal("175.50"));
        assertThat(aapl.currency()).isEqualTo("USD");
        assertThat(aapl.marketCap()).isNotNull();
    }

    @Test
    void parseQuoteResponse_indiaStocks_parsedCorrectly() throws IOException {
        String json = readWireMock("quote-india-full.json");

        List<QuoteData> results = parser.parseQuoteResponse(json);

        assertThat(results).hasSize(2);
        QuoteData reliance = results.stream().filter(q -> q.symbol().equals("RELIANCE.NS")).findFirst().orElseThrow();
        assertThat(reliance.currency()).isEqualTo("INR");
        assertThat(reliance.price()).isEqualByComparingTo(new BigDecimal("2900.00"));
    }

    @Test
    void parseQuoteResponse_nullMarketCap_returnsNullMarketCap() throws IOException {
        String json = readWireMock("quote-null-beta.json");

        List<QuoteData> results = parser.parseQuoteResponse(json);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).marketCap()).isNull();
    }

    @Test
    void parseQuoteResponse_emptyResult_returnsEmptyList() throws IOException {
        String json = readWireMock("quote-ticker-not-found.json");

        List<QuoteData> results = parser.parseQuoteResponse(json);

        assertThat(results).isEmpty();
    }

    @Test
    void parseQuoteResponse_malformedJson_throwsYahooParseException() {
        assertThatThrownBy(() -> parser.parseQuoteResponse("{not valid json"))
            .isInstanceOf(YahooParseException.class);
    }

    @Test
    void parseQuoteResponse_missingQuoteResponseNode_returnsEmptyList() {
        List<QuoteData> results = parser.parseQuoteResponse("{\"something\": \"else\"}");
        assertThat(results).isEmpty();
    }

    // ── parseSummaryResponse ──────────────────────────────────────────────

    @Test
    void parseSummaryResponse_fullValidResponse_mapsAllFieldsCorrectly() throws IOException {
        String json = readWireMock("summary-full.json");

        ProfileData profile = parser.parseSummaryResponse(json);

        assertThat(profile).isNotNull();
        assertThat(profile.sector()).isEqualTo("Technology");
        assertThat(profile.industry()).isEqualTo("Consumer Electronics");
        assertThat(profile.beta()).isEqualTo(1.24);
    }

    @Test
    void parseSummaryResponse_nullSector_returnsNullSector() throws IOException {
        String json = readWireMock("summary-null-sector.json");

        ProfileData profile = parser.parseSummaryResponse(json);

        assertThat(profile).isNotNull();
        assertThat(profile.sector()).isNull();
        assertThat(profile.industry()).isNull();
        assertThat(profile.beta()).isEqualTo(1.05);
    }

    @Test
    void parseSummaryResponse_nullBeta_returnsNullBeta() throws IOException {
        String json = readWireMock("summary-null-beta.json");

        ProfileData profile = parser.parseSummaryResponse(json);

        assertThat(profile).isNotNull();
        assertThat(profile.sector()).isEqualTo("Technology");
        assertThat(profile.beta()).isNull();
    }

    @Test
    void parseSummaryResponse_emptyResultArray_returnsNull() {
        String json = "{\"quoteSummary\":{\"result\":[],\"error\":null}}";

        ProfileData profile = parser.parseSummaryResponse(json);

        assertThat(profile).isNull();
    }

    @Test
    void parseSummaryResponse_malformedJson_throwsYahooParseException() {
        assertThatThrownBy(() -> parser.parseSummaryResponse("{bad"))
            .isInstanceOf(YahooParseException.class);
    }

    // ── helper ────────────────────────────────────────────────────────────

    private String readWireMock(String filename) throws IOException {
        Path path = Path.of("src/test/resources/wiremock/" + filename);
        return Files.readString(path);
    }
}
