package com.krikbuzz.service;

import com.krikbuzz.dto.PredictionDtos.*;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.entity.User;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PredictionRepository;
import com.krikbuzz.websocket.MatchWebSocketHandler;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final MatchWebSocketHandler webSocketHandler;

    public PredictionService(
            PredictionRepository predictionRepository,
            MatchRepository matchRepository,
            BallRepository ballRepository,
            MatchWebSocketHandler webSocketHandler) {
        this.predictionRepository = predictionRepository;
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.webSocketHandler = webSocketHandler;
    }

    @Transactional
    public PredictionResponse submitPrediction(String matchId, User user, PredictionRequest req) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found"));

        if (match.getStatus() == Match.MatchStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Match is already completed");
        }
        if (req.over() > match.getTotalOvers()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Over exceeds match total overs");
        }

        // Lock when the over has already started (any ball bowled in that innings+over, or match moved past it)
        if (req.innings() < match.getCurrentInnings()) {
            throw new ApiException(HttpStatus.CONFLICT, "Innings already finished; predictions are locked");
        }
        if (req.innings() == match.getCurrentInnings()) {
            long ballsInOver = ballRepository.countByMatchIdAndInningsAndOverNumber(matchId, req.innings(), req.over());
            int legalBalls = match.getCurrentInnings() == 2 ? match.getTeam2LegalBalls() : match.getTeam1LegalBalls();
            int currentOverStarted = (legalBalls / 6) + 1;
            if (ballsInOver > 0 || req.over() < currentOverStarted) {
                throw new ApiException(HttpStatus.CONFLICT, "Over " + req.over() + " has already started; predictions are locked");
            }
        }

        if (predictionRepository.findByMatchIdAndUserIdAndInningsAndOverNumber(
                matchId, user.getId(), req.innings(), req.over()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "You already submitted a prediction for this over");
        }

        Prediction prediction = new Prediction();
        prediction.setMatch(match);
        prediction.setUser(user);
        prediction.setInnings(req.innings());
        prediction.setOverNumber(req.over());
        prediction.setBucket(req.bucket());

        try {
            prediction = predictionRepository.save(prediction);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "Duplicate prediction for this over");
        }

        return PredictionResponse.from(prediction);
    }

    @Transactional
    public void scoreOver(String matchId, int innings, int overNumber, int actualRuns) {
        List<Prediction> pending = predictionRepository
                .findByMatchIdAndInningsAndOverNumberAndScoredFalse(matchId, innings, overNumber);
        if (pending.isEmpty()) return;

        String actualBucket = toBucket(actualRuns);
        for (Prediction p : pending) {
            int points = calculatePoints(p.getBucket(), actualBucket);
            p.setActualRuns(actualRuns);
            p.setPointsAwarded(points);
            p.setScored(true);
        }
        predictionRepository.saveAll(pending);
        webSocketHandler.broadcastEvent(matchId, "leaderboard", getLeaderboard(matchId));
    }

    public static String toBucket(int runs) {
        if (runs <= 5) return "0-5";
        if (runs <= 10) return "6-10";
        return "11+";
    }

    public static int calculatePoints(String predictedBucket, String actualBucket) {
        if (predictedBucket.equals(actualBucket)) return 10;
        int pIdx = bucketIndex(predictedBucket);
        int aIdx = bucketIndex(actualBucket);
        if (Math.abs(pIdx - aIdx) == 1) return 3;
        return 0;
    }

    private static int bucketIndex(String bucket) {
        return switch (bucket) {
            case "0-5" -> 0;
            case "6-10" -> 1;
            case "11+" -> 2;
            default -> -10;
        };
    }

    public List<LeaderboardEntryDto> getLeaderboard(String matchId) {
        if (!matchRepository.existsById(matchId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Match not found");
        }
        List<Prediction> all = predictionRepository.findByMatchIdOrderByCreatedAtDesc(matchId);
        Map<Long, int[]> agg = new HashMap<>(); // [points, correct, total]
        Map<Long, String> names = new HashMap<>();

        for (Prediction p : all) {
            Long uid = p.getUser().getId();
            names.put(uid, p.getUser().getName());
            int[] arr = agg.computeIfAbsent(uid, k -> new int[3]);
            arr[2] += 1;
            if (p.isScored() && p.getPointsAwarded() != null) {
                arr[0] += p.getPointsAwarded();
                if (p.getPointsAwarded() == 10) {
                    arr[1] += 1;
                }
            }
        }

        List<LeaderboardEntryDto> list = new ArrayList<>();
        for (var e : agg.entrySet()) {
            int[] arr = e.getValue();
            list.add(new LeaderboardEntryDto(0, e.getKey(), names.get(e.getKey()), arr[0], arr[1], arr[2]));
        }

        list.sort(Comparator
                .comparingInt(LeaderboardEntryDto::totalPoints).reversed()
                .thenComparingInt(LeaderboardEntryDto::correctPredictions).reversed()
                .thenComparing(LeaderboardEntryDto::userName));

        List<LeaderboardEntryDto> ranked = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            LeaderboardEntryDto item = list.get(i);
            ranked.add(new LeaderboardEntryDto(i + 1, item.userId(), item.userName(),
                    item.totalPoints(), item.correctPredictions(), item.totalPredictions()));
        }
        return ranked;
    }

    public List<PredictionResponse> getUserPredictions(String matchId, Long userId) {
        return predictionRepository.findByMatchIdAndUserIdOrderByInningsDescOverNumberDesc(matchId, userId)
                .stream().map(PredictionResponse::from).toList();
    }
}
