package com.krikbuzz.repository;

import com.krikbuzz.entity.Prediction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    Optional<Prediction> findByMatchIdAndUserIdAndInningsAndOverNumber(String matchId, Long userId, int innings, int overNumber);
    List<Prediction> findByMatchIdAndInningsAndOverNumberAndScoredFalse(String matchId, int innings, int overNumber);
    List<Prediction> findByMatchIdAndUserIdOrderByInningsDescOverNumberDesc(String matchId, Long userId);
    List<Prediction> findByMatchIdOrderByCreatedAtDesc(String matchId);

    @Modifying
    @Query("DELETE FROM Prediction p WHERE p.match.id = :matchId")
    void deleteByMatchId(@Param("matchId") String matchId);
}
