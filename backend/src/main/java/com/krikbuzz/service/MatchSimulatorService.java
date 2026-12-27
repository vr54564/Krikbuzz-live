package com.krikbuzz.service;

import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.MatchDto;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Player;
import com.krikbuzz.entity.Team;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PlayerRepository;
import com.krikbuzz.websocket.MatchWebSocketHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Random;

@Service
public class MatchSimulatorService {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final PlayerRepository playerRepository;
    private final MatchService matchService;
    private final PredictionService predictionService;
    private final AiService aiService;
    private final MatchWebSocketHandler webSocketHandler;
    private final boolean simulatorEnabled;
    private final Random random = new Random();

    private static final String[] WICKET_TYPES = {"BOWLED", "CAUGHT", "LBW", "RUN_OUT"};

    public MatchSimulatorService(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            PlayerRepository playerRepository,
            MatchService matchService,
            PredictionService predictionService,
            AiService aiService,
            MatchWebSocketHandler webSocketHandler,
            @Value("${app.simulator.enabled:true}") boolean simulatorEnabled) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.playerRepository = playerRepository;
        this.matchService = matchService;
        this.predictionService = predictionService;
        this.aiService = aiService;
        this.webSocketHandler = webSocketHandler;
        this.simulatorEnabled = simulatorEnabled;
    }

    @Scheduled(fixedDelayString = "${app.simulator.interval-ms:3000}")
    public void tickActiveSimulations() {
        if (!simulatorEnabled) return;
        List<Match> active = matchRepository.findBySimulationActiveTrue();
        for (Match m : active) {
            try {
                if (m.getStatus() == Match.MatchStatus.COMPLETED) {
                    if ("demo".equals(m.getId())) {
                        matchService.resetMatch(m.getId());
                    }
                    continue;
                }
                simulateNextBall(m.getId());
            } catch (Exception ignored) {
            }
        }
    }

    @Transactional
    public BallDto simulateNextBall(String matchId) {
        Match m = matchRepository.findById(matchId).orElseThrow();
        if (m.getStatus() == Match.MatchStatus.COMPLETED) {
            if ("demo".equals(matchId)) {
                matchService.resetMatch(matchId);
                m = matchRepository.findById(matchId).orElseThrow();
            } else {
                return null;
            }
        }
        if (m.getStatus() == Match.MatchStatus.UPCOMING) {
            m.setStatus(Match.MatchStatus.LIVE);
        }

        boolean inn2 = m.getCurrentInnings() == 2;
        int prevRuns = inn2 ? m.getTeam2Runs() : m.getTeam1Runs();
        int prevWickets = inn2 ? m.getTeam2Wickets() : m.getTeam1Wickets();
        int prevLegalBalls = inn2 ? m.getTeam2LegalBalls() : m.getTeam1LegalBalls();

        int currentOver = (prevLegalBalls / 6) + 1;
        int nextLegalBallInOver = (prevLegalBalls % 6) + 1;

        // Generate realistic cricket outcome
        int roll = random.nextInt(100);
        int batRuns = 0;
        int extras = 0;
        Ball.ExtraType extraType = Ball.ExtraType.NONE;
        boolean legal = true;
        boolean wicket = false;
        String wicketType = "NONE";

        if (roll < 28) {
            batRuns = 0; // dot ball
        } else if (roll < 62) {
            batRuns = 1;
        } else if (roll < 74) {
            batRuns = 2;
        } else if (roll < 77) {
            batRuns = 3;
        } else if (roll < 87) {
            batRuns = 4;
        } else if (roll < 92) {
            batRuns = 6;
        } else if (roll < 95) {
            extraType = Ball.ExtraType.WIDE;
            extras = 1;
            legal = false;
        } else if (roll < 97) {
            extraType = Ball.ExtraType.NO_BALL;
            extras = 1;
            batRuns = random.nextBoolean() ? 1 : 0;
            legal = false;
        } else {
            wicket = true;
            wicketType = WICKET_TYPES[random.nextInt(WICKET_TYPES.length)];
        }

        int newLegalBalls = legal ? prevLegalBalls + 1 : prevLegalBalls;
        int newRuns = prevRuns + batRuns + extras;
        int newWickets = wicket ? Math.min(10, prevWickets + 1) : prevWickets;
        int nextSeq = m.getLastSeq() + 1;

        String oversDisplay = MatchDto.formatOvers(newLegalBalls);
        double runRate = MatchDto.calcRunRate(newRuns, newLegalBalls);

        Ball ball = new Ball();
        ball.setMatch(m);
        ball.setSeq(nextSeq);
        ball.setInnings(m.getCurrentInnings());
        ball.setOverNumber(currentOver);
        ball.setBallNumber(legal ? nextLegalBallInOver : (prevLegalBalls % 6));
        ball.setLegal(legal);
        ball.setRuns(batRuns);
        ball.setExtras(extras);
        ball.setExtraType(extraType);
        ball.setWicket(wicket);
        ball.setWicketType(wicketType);
        ball.setBatsmanName(m.getCurrentStrikerName());
        ball.setBowlerName(m.getCurrentBowlerName());
        ball.setTotalRuns(newRuns);
        ball.setTotalWickets(newWickets);
        ball.setOversDisplay(oversDisplay);
        ball.setRunRate(runRate);

        String fallbackCommentary = aiService.buildFallbackCommentary(ball);
        ball.setCommentary(fallbackCommentary);
        ball = ballRepository.save(ball);

        // Update match totals
        m.setLastSeq(nextSeq);
        if (inn2) {
            m.setTeam2Runs(newRuns);
            m.setTeam2Wickets(newWickets);
            m.setTeam2LegalBalls(newLegalBalls);
        } else {
            m.setTeam1Runs(newRuns);
            m.setTeam1Wickets(newWickets);
            m.setTeam1LegalBalls(newLegalBalls);
        }

        // Update striker/non-striker on wicket or odd runs
        if (wicket && newWickets < 10) {
            List<Player> batPlayers = playerRepository.findByTeamIdOrderByBattingOrderAsc(m.getBattingTeam().getId());
            int nextIdx = Math.min(newWickets + 1, Math.max(0, batPlayers.size() - 1));
            String nextBat = batPlayers.isEmpty()
                    ? m.getBattingTeam().getShortName() + " Batter " + (newWickets + 2)
                    : batPlayers.get(nextIdx).getName();
            m.setCurrentStrikerName(nextBat);
        } else if (batRuns % 2 == 1) {
            String tmp = m.getCurrentStrikerName();
            m.setCurrentStrikerName(m.getCurrentNonStrikerName());
            m.setCurrentNonStrikerName(tmp);
        }

        // Check over completion
        boolean overCompleted = legal && (newLegalBalls % 6 == 0);
        if (overCompleted) {
            int overRuns = ballRepository.findByMatchIdAndInningsAndOverNumberOrderBySeqAsc(
                    m.getId(), m.getCurrentInnings(), currentOver)
                    .stream().mapToInt(b -> b.getRuns() + b.getExtras()).sum();
            predictionService.scoreOver(m.getId(), m.getCurrentInnings(), currentOver, overRuns);

            // Swap ends & rotate bowler
            String tmp = m.getCurrentStrikerName();
            m.setCurrentStrikerName(m.getCurrentNonStrikerName());
            m.setCurrentNonStrikerName(tmp);

            List<Player> bowlPlayers = playerRepository.findByTeamIdOrderByBattingOrderAsc(m.getBowlingTeam().getId());
            if (!bowlPlayers.isEmpty()) {
                int completedOvers = newLegalBalls / 6;
                int bowlerIdx = bowlPlayers.size() - 1 - (completedOvers % Math.min(4, bowlPlayers.size()));
                m.setCurrentBowlerName(bowlPlayers.get(Math.max(0, bowlerIdx)).getName());
            }
        }

        // Check innings / match completion
        int maxBalls = m.getTotalOvers() * 6;
        if (!inn2 && (newLegalBalls >= maxBalls || newWickets >= 10)) {
            m.setTargetScore(newRuns + 1);
            m.setCurrentInnings(2);
            Team prevBat = m.getBattingTeam();
            Team prevBowl = m.getBowlingTeam();
            m.setBattingTeam(prevBowl);
            m.setBowlingTeam(prevBat);
            matchService.assignInitialPlayers(m, prevBowl, prevBat);
        } else if (inn2) {
            Integer target = m.getTargetScore();
            if (target != null && newRuns >= target) {
                m.setStatus(Match.MatchStatus.COMPLETED);
                int wicketsLeft = 10 - newWickets;
                m.setResultSummary(m.getTeam2().getName() + " won by " + wicketsLeft + " wicket" + (wicketsLeft == 1 ? "" : "s"));
            } else if (newLegalBalls >= maxBalls || newWickets >= 10) {
                m.setStatus(Match.MatchStatus.COMPLETED);
                if (target != null && newRuns == target - 1) {
                    m.setResultSummary("Match Tied!");
                } else {
                    int margin = (target != null ? (target - 1) : m.getTeam1Runs()) - newRuns;
                    m.setResultSummary(m.getTeam1().getName() + " won by " + Math.max(1, margin) + " run" + (margin == 1 ? "" : "s"));
                }
            }
        }

        m.setUpdatedAt(Instant.now());
        m = matchRepository.save(m);

        BallDto ballDto = BallDto.from(ball);
        MatchDto matchDto = MatchDto.from(m);

        // Broadcast immediately (< 1s) without waiting for external AI
        webSocketHandler.broadcastBall(m.getId(), ballDto, matchDto);
        // Generate & store AI commentary asynchronously
        aiService.generateAndStoreCommentaryAsync(m, ball, fallbackCommentary);

        return ballDto;
    }
}
