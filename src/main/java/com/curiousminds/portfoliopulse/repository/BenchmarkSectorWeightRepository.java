package com.curiousminds.portfoliopulse.repository;

import com.curiousminds.portfoliopulse.entity.BenchmarkSectorWeight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BenchmarkSectorWeightRepository extends JpaRepository<BenchmarkSectorWeight, Long> {
    List<BenchmarkSectorWeight> findByBenchmarkId(Long benchmarkId);
}
