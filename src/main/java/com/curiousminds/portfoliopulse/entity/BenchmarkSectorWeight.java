package com.curiousminds.portfoliopulse.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "benchmark_sector_weights")
public class BenchmarkSectorWeight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "benchmark_id", nullable = false)
    private Benchmark benchmark;

    @Column(nullable = false)
    private String sector;

    @Column(nullable = false, precision = 6, scale = 4)
    private BigDecimal weight;

    public BenchmarkSectorWeight() {}

    public BenchmarkSectorWeight(Benchmark benchmark, String sector, BigDecimal weight) {
        this.benchmark = benchmark;
        this.sector = sector;
        this.weight = weight;
    }

    public Long getId() { return id; }
    public Benchmark getBenchmark() { return benchmark; }
    public void setBenchmark(Benchmark benchmark) { this.benchmark = benchmark; }
    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }
    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }
}
