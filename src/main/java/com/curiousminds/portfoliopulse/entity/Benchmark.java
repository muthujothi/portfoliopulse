package com.curiousminds.portfoliopulse.entity;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "benchmarks")
public class Benchmark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String ticker;

    @Column(nullable = false, length = 5)
    private String market;  // "US" or "IN"

    @OneToMany(mappedBy = "benchmark", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<BenchmarkSectorWeight> sectorWeights;

    public Benchmark() {}

    public Benchmark(String name, String ticker, String market) {
        this.name = name;
        this.ticker = ticker;
        this.market = market;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTicker() { return ticker; }
    public void setTicker(String ticker) { this.ticker = ticker; }
    public String getMarket() { return market; }
    public void setMarket(String market) { this.market = market; }
    public List<BenchmarkSectorWeight> getSectorWeights() { return sectorWeights; }
    public void setSectorWeights(List<BenchmarkSectorWeight> sectorWeights) { this.sectorWeights = sectorWeights; }
}
