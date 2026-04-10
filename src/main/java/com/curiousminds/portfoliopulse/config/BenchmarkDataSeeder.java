package com.curiousminds.portfoliopulse.config;

import com.curiousminds.portfoliopulse.entity.Benchmark;
import com.curiousminds.portfoliopulse.entity.BenchmarkSectorWeight;
import com.curiousminds.portfoliopulse.repository.BenchmarkRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Component
public class BenchmarkDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BenchmarkDataSeeder.class);

    private final BenchmarkRepository benchmarkRepository;
    private final ObjectMapper objectMapper;

    public BenchmarkDataSeeder(BenchmarkRepository benchmarkRepository, ObjectMapper objectMapper) {
        this.benchmarkRepository = benchmarkRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(String... args) throws Exception {
        if (benchmarkRepository.count() > 0) {
            log.info("Benchmarks already seeded, skipping.");
            return;
        }

        InputStream inputStream = new ClassPathResource("data/benchmark-compositions.json").getInputStream();
        JsonNode root = objectMapper.readTree(inputStream);

        List<Benchmark> benchmarks = new ArrayList<>();

        for (JsonNode node : root) {
            String name = node.get("name").asText();
            String ticker = node.get("ticker").asText();
            String market = node.get("market").asText();

            Benchmark benchmark = new Benchmark(name, ticker, market);

            List<BenchmarkSectorWeight> weights = new ArrayList<>();
            JsonNode sectorWeightsNode = node.get("sectorWeights");
            Iterator<Map.Entry<String, JsonNode>> fields = sectorWeightsNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                weights.add(new BenchmarkSectorWeight(benchmark, entry.getKey(),
                        new BigDecimal(entry.getValue().asText())));
            }
            benchmark.setSectorWeights(weights);
            benchmarks.add(benchmark);
        }

        benchmarkRepository.saveAll(benchmarks);
        log.info("Seeded {} benchmarks successfully.", benchmarks.size());
    }
}
