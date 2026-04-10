package com.curiousminds.portfoliopulse.controller;

import com.curiousminds.portfoliopulse.entity.Benchmark;
import com.curiousminds.portfoliopulse.repository.BenchmarkRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/benchmarks")
public class BenchmarkController {

    private final BenchmarkRepository benchmarkRepository;

    public BenchmarkController(BenchmarkRepository benchmarkRepository) {
        this.benchmarkRepository = benchmarkRepository;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, String>>> getAllBenchmarks() {
        List<Map<String, String>> benchmarks = benchmarkRepository.findAll().stream()
                .map(b -> Map.of(
                        "name",   b.getName(),
                        "ticker", b.getTicker(),
                        "market", b.getMarket()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(benchmarks);
    }
}
