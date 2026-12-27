package com.krikbuzz.repository;

import com.krikbuzz.entity.AiCommentary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiCommentaryRepository extends JpaRepository<AiCommentary, Long> {
    @Modifying
    @Query("DELETE FROM AiCommentary a WHERE a.match.id = :matchId")
    void deleteByMatchId(@Param("matchId") String matchId);
}
