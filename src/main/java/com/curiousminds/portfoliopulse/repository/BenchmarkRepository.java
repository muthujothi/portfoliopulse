package com.curiousminds.portfoliopulse.repository;

import com.curiousminds.portfoliopulse.entity.Benchmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BenchmarkRepository extends JpaRepository<Benchmark, Long> {
    List<Benchmark> findByMarket(String market);
}
