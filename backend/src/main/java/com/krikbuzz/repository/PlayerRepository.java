package com.krikbuzz.repository;

import com.krikbuzz.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    List<Player> findByTeamIdOrderByBattingOrderAsc(Long teamId);
}
