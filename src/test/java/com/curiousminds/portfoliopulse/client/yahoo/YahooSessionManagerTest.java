package com.curiousminds.portfoliopulse.client.yahoo;

import okhttp3.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class YahooSessionManagerTest {

    @Mock
    private OkHttpClient httpClient;

    @Mock
    private Call mockCall;

    private YahooSessionManager sessionManager;

    private static final String USER_AGENT = "Mozilla/5.0 Test";
    private static final String BASE_URL = "http://localhost:8089";

    @BeforeEach
    void setUp() {
        sessionManager = new YahooSessionManager(httpClient, BASE_URL, 300L, USER_AGENT);
    }

    @Test
    void isValid_noSession_returnsFalse() {
        assertThat(sessionManager.isValid()).isFalse();
    }

    @Test
    void refreshIfNeeded_freshStart_fetchesCookieAndCrumb() throws IOException {
        stubCookieResponse("abc123");
        stubCrumbResponse("validCrumb999");

        sessionManager.refreshIfNeeded();

        assertThat(sessionManager.isValid()).isTrue();
        assertThat(sessionManager.getCrumb()).isEqualTo("validCrumb999");
    }

    @Test
    void refreshIfNeeded_validSession_doesNotRefetch() throws IOException {
        stubCookieResponse("abc123");
        stubCrumbResponse("validCrumb999");
        sessionManager.refreshIfNeeded(); // first call — fetches

        sessionManager.refreshIfNeeded(); // second call — should not re-fetch

        // OkHttpClient.newCall should have been called exactly twice (once for cookie, once for crumb)
        verify(httpClient, times(2)).newCall(any());
    }

    @Test
    void refreshIfNeeded_corruptCrumb_throwsYahooSessionException() throws IOException {
        stubCookieResponse("abc123");
        stubCrumbResponse("Too Many Requests");

        assertThatThrownBy(() -> sessionManager.refreshIfNeeded())
            .isInstanceOf(YahooSessionException.class)
            .hasMessageContaining("corrupt crumb");
    }

    @Test
    void invalidate_afterValidSession_makesSessionInvalid() throws IOException {
        stubCookieResponse("abc123");
        stubCrumbResponse("validCrumb999");
        sessionManager.refreshIfNeeded();
        assertThat(sessionManager.isValid()).isTrue();

        sessionManager.invalidate();

        assertThat(sessionManager.isValid()).isFalse();
    }

    @Test
    void refreshIfNeeded_concurrentCalls_onlyOneHttpFetch() throws Exception {
        AtomicInteger fetchCount = new AtomicInteger(0);

        // Build responses for cookie and crumb
        Response cookieResp = new Response.Builder()
            .request(new Request.Builder().url("https://fc.yahoo.com").build())
            .protocol(Protocol.HTTP_1_1).code(200).message("OK")
            .header("Set-Cookie", "B=abc123; path=/")
            .body(ResponseBody.create("", MediaType.get("text/plain")))
            .build();
        Response crumbResp = new Response.Builder()
            .request(new Request.Builder().url(BASE_URL + "/v1/test/getcrumb").build())
            .protocol(Protocol.HTTP_1_1).code(200).message("OK")
            .body(ResponseBody.create("validCrumb999", MediaType.get("text/plain")))
            .build();

        // Use a fresh mock client just for this test — not the shared @Mock field
        OkHttpClient countingClient = mock(OkHttpClient.class);
        Call cookieCall = mock(Call.class);
        Call crumbCall = mock(Call.class);
        when(cookieCall.execute()).thenReturn(cookieResp);
        when(crumbCall.execute()).thenReturn(crumbResp);
        doAnswer(inv -> {
            fetchCount.incrementAndGet();
            Request req = inv.getArgument(0);
            if (req.url().toString().contains("fc.yahoo.com")) return cookieCall;
            return crumbCall;
        }).when(countingClient).newCall(any());

        YahooSessionManager sm = new YahooSessionManager(countingClient, BASE_URL, 300L, USER_AGENT);

        int threadCount = 10;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);
        List<Exception> errors = new ArrayList<>();

        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        for (int i = 0; i < threadCount; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    sm.refreshIfNeeded();
                } catch (Exception e) {
                    synchronized (errors) { errors.add(e); }
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        done.await();
        pool.shutdown();

        // Only 2 HTTP calls should have been made (1 cookie + 1 crumb), regardless of thread count
        assertThat(fetchCount.get()).isEqualTo(2);
        assertThat(errors).isEmpty();
    }

    @Test
    void isCorruptCrumb_variousInputs_detectsCorrectly() {
        assertThat(YahooSessionManager.isCorruptCrumb(null)).isTrue();
        assertThat(YahooSessionManager.isCorruptCrumb("")).isTrue();
        assertThat(YahooSessionManager.isCorruptCrumb("Too Many Requests")).isTrue();
        assertThat(YahooSessionManager.isCorruptCrumb("Edge: Too Many Requests")).isTrue();
        assertThat(YahooSessionManager.isCorruptCrumb("abc123XYZ")).isFalse();
        assertThat(YahooSessionManager.isCorruptCrumb("validCrumbToken")).isFalse();
    }

    // ── stub helpers ──────────────────────────────────────────────────────

    private void stubCookieResponse(String cookieValue) throws IOException {
        Response cookieResp = new Response.Builder()
            .request(new Request.Builder().url("https://fc.yahoo.com").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200).message("OK")
            .header("Set-Cookie", "B=" + cookieValue + "; path=/")
            .body(ResponseBody.create("", MediaType.get("text/plain")))
            .build();
        when(httpClient.newCall(argThat(r -> r != null && r.url().toString().contains("fc.yahoo.com"))))
            .thenReturn(mockCall);
        when(mockCall.execute()).thenReturn(cookieResp);
    }

    private void stubCrumbResponse(String crumbValue) throws IOException {
        Response crumbResp = new Response.Builder()
            .request(new Request.Builder().url(BASE_URL + "/v1/test/getcrumb").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200).message("OK")
            .body(ResponseBody.create(crumbValue, MediaType.get("text/plain")))
            .build();
        when(httpClient.newCall(argThat(r -> r != null && r.url().toString().contains("getcrumb"))))
            .thenReturn(mockCall);
        when(mockCall.execute()).thenReturn(crumbResp);
    }

    private void stubCookieResponseMulti(String cookieValue, int times) throws IOException {
        Response cookieResp = new Response.Builder()
            .request(new Request.Builder().url("https://fc.yahoo.com").build())
            .protocol(Protocol.HTTP_1_1).code(200).message("OK")
            .header("Set-Cookie", "B=" + cookieValue + "; path=/")
            .body(ResponseBody.create("", MediaType.get("text/plain")))
            .build();
        when(httpClient.newCall(argThat(r -> r != null && r.url().toString().contains("fc.yahoo.com"))))
            .thenReturn(mockCall);
        when(mockCall.execute()).thenReturn(cookieResp);
    }

    private void stubCrumbResponseMulti(String crumbValue, int times) throws IOException {
        Response crumbResp = new Response.Builder()
            .request(new Request.Builder().url(BASE_URL + "/v1/test/getcrumb").build())
            .protocol(Protocol.HTTP_1_1).code(200).message("OK")
            .body(ResponseBody.create(crumbValue, MediaType.get("text/plain")))
            .build();
        when(httpClient.newCall(argThat(r -> r != null && r.url().toString().contains("getcrumb"))))
            .thenReturn(mockCall);
        when(mockCall.execute()).thenReturn(crumbResp);
    }
}
