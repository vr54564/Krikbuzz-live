package com.krikbuzz.repository;

import com.krikbuzz.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, String> {
    List<Match> findBySimulationActiveTrue();
}
