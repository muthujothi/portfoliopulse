package com.curiousminds.portfoliopulse.client.yahoo;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

@Component
public class YahooSessionManager {

    private static final Logger log = LoggerFactory.getLogger(YahooSessionManager.class);

    private static final String CONSENT_URL = "https://finance.yahoo.com";
    private static final String CRUMB_URL_TEMPLATE = "%s/v1/test/getcrumb";

    private volatile String cookie;
    private volatile String crumb;
    private volatile Instant createdAt;

    private final ReentrantLock sessionLock = new ReentrantLock();
    private final OkHttpClient httpClient;
    private final String baseUrl;
    private final long sessionMaxAgeSec;
    private final String userAgent;

    public YahooSessionManager(
            OkHttpClient httpClient,
            @Value("${app.yahoo.base-url}") String baseUrl,
            @Value("${app.yahoo.session-max-age-sec:300}") long sessionMaxAgeSec,
            @Value("${app.yahoo.user-agent}") String userAgent) {
        this.httpClient = httpClient;
        this.baseUrl = baseUrl;
        this.sessionMaxAgeSec = sessionMaxAgeSec;
        this.userAgent = userAgent;
    }

    public boolean isValid() {
        return cookie != null
                && crumb != null
                && createdAt != null
                && !isCorruptCrumb(crumb)
                && Instant.now().isBefore(createdAt.plus(Duration.ofSeconds(sessionMaxAgeSec)));
    }

    /**
     * Thread-safe: ensures only one thread refreshes the session at a time.
     * Other threads wait and reuse the refreshed session.
     */
    public void refreshIfNeeded() {
        if (isValid()) return;
        sessionLock.lock();
        try {
            if (isValid()) return; // double-check after acquiring lock
            fetchNewSession();
        } finally {
            sessionLock.unlock();
        }
    }

    /** Force-invalidate session (called on HTTP 401 from API). */
    public void invalidate() {
        this.cookie = null;
        this.crumb = null;
        this.createdAt = null;
    }

    public String getCookie() { return cookie; }
    public String getCrumb()  { return crumb;  }

    // ── internals ────────────────────────────────────────────────────────

    private void fetchNewSession() {
        log.info("Refreshing Yahoo Finance session...");
        String fetchedCookie = fetchCookie();
        String fetchedCrumb  = fetchCrumb(fetchedCookie);

        if (isCorruptCrumb(fetchedCrumb)) {
            log.warn("Received corrupt crumb from Yahoo Finance: '{}'", fetchedCrumb);
            throw new YahooSessionException("Yahoo Finance returned a corrupt crumb token. Possible rate limiting.");
        }

        this.cookie    = fetchedCookie;
        this.crumb     = fetchedCrumb;
        this.createdAt = Instant.now();
        log.info("Yahoo Finance session established successfully.");
    }

    private String fetchCookie() {
        Request request = new Request.Builder()
                .url(CONSENT_URL)
                .header("User-Agent", userAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            // Collect ALL Set-Cookie headers — finance.yahoo.com sets multiple (A1, A3, A1S, etc.)
            List<String> setCookieHeaders = response.headers("Set-Cookie");
            if (setCookieHeaders.isEmpty()) {
                log.warn("No Set-Cookie headers received from {}", CONSENT_URL);
                return "";
            }

            // Build a combined cookie string from all Set-Cookie values
            StringBuilder cookieBuilder = new StringBuilder();
            for (String header : setCookieHeaders) {
                // Each header is "NAME=VALUE; Path=...; ..." — extract just NAME=VALUE
                String nameValue = header.split(";")[0].trim();
                if (!nameValue.isEmpty()) {
                    if (cookieBuilder.length() > 0) cookieBuilder.append("; ");
                    cookieBuilder.append(nameValue);
                }
            }
            String combined = cookieBuilder.toString();
            log.debug("Captured {} cookies from {}: {}", setCookieHeaders.size(), CONSENT_URL,
                    combined.length() > 80 ? combined.substring(0, 80) + "…" : combined);
            return combined;
        } catch (IOException e) {
            throw new YahooSessionException("Failed to fetch Yahoo Finance session cookie", e);
        }
    }

    private String fetchCrumb(String sessionCookie) {
        String crumbUrl = String.format(CRUMB_URL_TEMPLATE, baseUrl);
        Request.Builder builder = new Request.Builder()
                .url(crumbUrl)
                .header("User-Agent", userAgent)
                .header("Accept", "text/plain,application/json");

        if (sessionCookie != null && !sessionCookie.isBlank()) {
            builder.header("Cookie", sessionCookie);
        }

        Request request = builder.build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (response.body() == null) return "";
            return response.body().string().trim();
        } catch (IOException e) {
            throw new YahooSessionException("Failed to fetch Yahoo Finance crumb", e);
        }
    }

    static boolean isCorruptCrumb(String crumb) {
        if (crumb == null || crumb.isBlank()) return true;
        String lower = crumb.toLowerCase();
        return lower.contains("too many") || lower.contains("request") || lower.contains("error");
    }
}
