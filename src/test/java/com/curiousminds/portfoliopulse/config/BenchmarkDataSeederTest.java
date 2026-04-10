package com.curiousminds.portfoliopulse.config;

import com.curiousminds.portfoliopulse.entity.Benchmark;
import com.curiousminds.portfoliopulse.entity.BenchmarkSectorWeight;
import com.curiousminds.portfoliopulse.repository.BenchmarkRepository;
import com.curiousminds.portfoliopulse.repository.BenchmarkSectorWeightRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
@SpringBootTest
@ActiveProfiles("test")
class BenchmarkDataSeederTest {

    @Autowired
    private BenchmarkRepository benchmarkRepository;

    @Autowired
    private BenchmarkSectorWeightRepository sectorWeightRepository;

    @Test
    void shouldSeedExactlyTenBenchmarks() {
        assertThat(benchmarkRepository.count()).isEqualTo(10);
    }

    @Test
    void shouldSeedSixUSBenchmarks() {
        List<Benchmark> usBenchmarks = benchmarkRepository.findByMarket("US");
        assertThat(usBenchmarks).hasSize(6);
    }

    @Test
    void shouldSeedFourIndiaBenchmarks() {
        List<Benchmark> inBenchmarks = benchmarkRepository.findByMarket("IN");
        assertThat(inBenchmarks).hasSize(4);
    }

    @Test
    void allBenchmarksShouldHaveAtLeastFiveSectorWeights() {
        List<Benchmark> all = benchmarkRepository.findAll();
        for (Benchmark b : all) {
            List<BenchmarkSectorWeight> weights = sectorWeightRepository.findByBenchmarkId(b.getId());
            assertThat(weights)
                .as("Benchmark '%s' should have at least 5 sector weights", b.getName())
                .hasSizeGreaterThanOrEqualTo(5);
        }
    }

    @Test
    void eachBenchmarkSectorWeightsShouldSumToApproximatelyOne() {
        List<Benchmark> all = benchmarkRepository.findAll();
        for (Benchmark b : all) {
            List<BenchmarkSectorWeight> weights = sectorWeightRepository.findByBenchmarkId(b.getId());
            BigDecimal sum = weights.stream()
                .map(BenchmarkSectorWeight::getWeight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            assertThat(sum.doubleValue())
                .as("Sector weights for '%s' should sum to ~1.0", b.getName())
                .isBetween(0.99, 1.01);
        }
    }

    @Test
    void shouldContainSP500WithTechnologyWeightAbove20Percent() {
        Benchmark sp500 = benchmarkRepository.findAll().stream()
            .filter(b -> b.getName().equals("S&P 500"))
            .findFirst()
            .orElseThrow(() -> new AssertionError("S&P 500 benchmark not found"));

        List<BenchmarkSectorWeight> weights = sectorWeightRepository.findByBenchmarkId(sp500.getId());
        BenchmarkSectorWeight techWeight = weights.stream()
            .filter(w -> w.getSector().equals("Technology"))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Technology sector not found in S&P 500"));

        assertThat(techWeight.getWeight().doubleValue())
            .as("S&P 500 Technology weight should be > 20%")
            .isGreaterThan(0.20);
    }

    @Test
    void shouldContainNifty50InIndiaMarket() {
        List<Benchmark> inBenchmarks = benchmarkRepository.findByMarket("IN");
        assertThat(inBenchmarks)
            .extracting(Benchmark::getName)
            .contains("Nifty 50");
    }

    @Test
    void benchmarksShouldHaveNonBlankTickers() {
        List<Benchmark> all = benchmarkRepository.findAll();
        assertThat(all)
            .allSatisfy(b -> assertThat(b.getTicker())
                .as("Benchmark '%s' should have a non-blank ticker", b.getName())
                .isNotBlank());
    }
}
