package com.krikbuzz.service;

import com.krikbuzz.dto.AdminDtos.CreateMatchRequest;
import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.MatchDto;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Player;
import com.krikbuzz.entity.Team;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final BallRepository ballRepository;
    private final AiCommentaryRepository aiCommentaryRepository;
    private final PredictionRepository predictionRepository;

    public MatchService(
            MatchRepository matchRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            BallRepository ballRepository,
            AiCommentaryRepository aiCommentaryRepository,
            PredictionRepository predictionRepository) {
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.ballRepository = ballRepository;
        this.aiCommentaryRepository = aiCommentaryRepository;
        this.predictionRepository = predictionRepository;
    }

    public List<MatchDto> getAllMatches() {
        return matchRepository.findAll().stream().map(MatchDto::from).toList();
    }

    public Match getMatchEntity(String id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + id));
    }

    public MatchDto getMatch(String id) {
        return MatchDto.from(getMatchEntity(id));
    }

    public List<BallDto> getBallsSince(String matchId, int since) {
        if (!matchRepository.existsById(matchId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match not found: " + matchId);
        }
        return ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since)
                .stream().map(BallDto::from).toList();
    }

    @Transactional
    public MatchDto createMatch(CreateMatchRequest req) {
        String id = req.id().trim().toLowerCase().replaceAll("[^a-z0-9-]", "-");
        if (matchRepository.existsById(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Match ID already exists: " + id);
        }
        Team t1 = teamRepository.findById(req.team1Id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Team 1 not found"));
        Team t2 = teamRepository.findById(req.team2Id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Team 2 not found"));
        if (t1.getId().equals(t2.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Team 1 and Team 2 must be different");
        }

        Match m = new Match();
        m.setId(id);
        m.setTitle(req.title().trim());
        m.setVenue(req.venue().trim());
        m.setFormat("T20");
        m.setStatus(Match.MatchStatus.LIVE);
        m.setTeam1(t1);
        m.setTeam2(t2);
        m.setBattingTeam(t1);
        m.setBowlingTeam(t2);
        m.setTotalOvers(req.totalOvers());
        m.setCurrentInnings(1);
        m.setSimulationActive(req.simulationActive());
        assignInitialPlayers(m, t1, t2);
        m.setUpdatedAt(Instant.now());

        return MatchDto.from(matchRepository.save(m));
    }

    @Transactional
    public MatchDto resetMatch(String matchId) {
        Match m = getMatchEntity(matchId);
        aiCommentaryRepository.deleteByMatchId(matchId);
        ballRepository.deleteByMatchId(matchId);
        predictionRepository.deleteByMatchId(matchId);

        m.setStatus(Match.MatchStatus.LIVE);
        m.setCurrentInnings(1);
        m.setBattingTeam(m.getTeam1());
        m.setBowlingTeam(m.getTeam2());
        m.setTeam1Runs(0);
        m.setTeam1Wickets(0);
        m.setTeam1LegalBalls(0);
        m.setTeam2Runs(0);
        m.setTeam2Wickets(0);
        m.setTeam2LegalBalls(0);
        m.setTargetScore(null);
        m.setLastSeq(0);
        m.setResultSummary(null);
        assignInitialPlayers(m, m.getTeam1(), m.getTeam2());
        m.setUpdatedAt(Instant.now());

        return MatchDto.from(matchRepository.save(m));
    }

    public void assignInitialPlayers(Match m, Team batting, Team bowling) {
        List<Player> batPlayers = playerRepository.findByTeamIdOrderByBattingOrderAsc(batting.getId());
        List<Player> bowlPlayers = playerRepository.findByTeamIdOrderByBattingOrderAsc(bowling.getId());

        m.setCurrentStrikerName(batPlayers.size() > 0 ? batPlayers.get(0).getName() : batting.getShortName() + " Opener 1");
        m.setCurrentNonStrikerName(batPlayers.size() > 1 ? batPlayers.get(1).getName() : batting.getShortName() + " Opener 2");
        m.setCurrentBowlerName(!bowlPlayers.isEmpty() ? bowlPlayers.get(bowlPlayers.size() - 1).getName() : bowling.getShortName() + " Pacer");
    }
}
