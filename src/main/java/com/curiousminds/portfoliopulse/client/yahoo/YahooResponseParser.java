package com.curiousminds.portfoliopulse.client.yahoo;

import com.curiousminds.portfoliopulse.client.yahoo.dto.ProfileData;
import com.curiousminds.portfoliopulse.client.yahoo.dto.QuoteData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class YahooResponseParser {

    private static final Logger log = LoggerFactory.getLogger(YahooResponseParser.class);
    private final ObjectMapper objectMapper;

    public YahooResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Parses a /v7/finance/quote response body.
     * Returns one QuoteData per ticker found. Tickers absent from result are simply
     * not included — the caller treats them as not-found.
     *
     * Yahoo response shape:
     * {
     *   "quoteResponse": {
     *     "result": [
     *       { "symbol": "AAPL", "shortName": "Apple Inc.",
     *         "regularMarketPrice": 175.50, "currency": "USD",
     *         "marketCap": 2750000000000 }
     *     ],
     *     "error": null
     *   }
     * }
     */
    public List<QuoteData> parseQuoteResponse(String json) {
        List<QuoteData> results = new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode resultArray = root.path("quoteResponse").path("result");
            if (resultArray.isMissingNode() || !resultArray.isArray()) {
                return results;
            }
            for (JsonNode item : resultArray) {
                String symbol = textOrNull(item, "symbol");
                if (symbol == null) continue;

                String shortName = textOrNull(item, "shortName");
                BigDecimal price = decimalOrNull(item, "regularMarketPrice");
                String currency = textOrNull(item, "currency");
                BigDecimal marketCap = decimalOrNull(item, "marketCap");

                results.add(new QuoteData(symbol, shortName, price, currency, marketCap));
            }
        } catch (Exception e) {
            log.error("Failed to parse quote response: {}", e.getMessage());
            throw new YahooParseException("Failed to parse quote response", e);
        }
        return results;
    }

    /**
     * Parses a /v10/finance/quoteSummary/{ticker}?modules=assetProfile,defaultKeyStatistics response.
     * Returns null if parsing fails entirely (not-found scenario).
     *
     * Yahoo response shape:
     * {
     *   "quoteSummary": {
     *     "result": [
     *       {
     *         "assetProfile": { "sector": "Technology", "industry": "Consumer Electronics" },
     *         "defaultKeyStatistics": { "beta": { "raw": 1.24 } }
     *       }
     *     ],
     *     "error": null
     *   }
     * }
     */
    public ProfileData parseSummaryResponse(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode resultArray = root.path("quoteSummary").path("result");
            if (resultArray.isMissingNode() || !resultArray.isArray() || resultArray.isEmpty()) {
                return null;
            }
            JsonNode result = resultArray.get(0);

            // Sector and industry from assetProfile
            JsonNode profile = result.path("assetProfile");
            String sector = profile.isMissingNode() ? null : textOrNull(profile, "sector");
            String industry = profile.isMissingNode() ? null : textOrNull(profile, "industry");

            // Beta from defaultKeyStatistics.beta.raw
            Double beta = null;
            JsonNode stats = result.path("defaultKeyStatistics");
            if (!stats.isMissingNode()) {
                JsonNode betaNode = stats.path("beta");
                if (!betaNode.isMissingNode() && !betaNode.isNull()) {
                    JsonNode rawNode = betaNode.path("raw");
                    if (!rawNode.isMissingNode() && !rawNode.isNull()) {
                        beta = rawNode.asDouble();
                    }
                }
            }

            return new ProfileData(sector, industry, beta);
        } catch (Exception e) {
            log.error("Failed to parse summary response: {}", e.getMessage());
            throw new YahooParseException("Failed to parse summary response", e);
        }
    }

    // ── helpers ──────────────────────────────────────────────────────────

    private String textOrNull(JsonNode node, String field) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull() || child.isMissingNode()) return null;
        String val = child.asText(null);
        return (val == null || val.isBlank()) ? null : val;
    }

    private BigDecimal decimalOrNull(JsonNode node, String field) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull() || child.isMissingNode()) return null;
        try {
            return new BigDecimal(child.asText());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
