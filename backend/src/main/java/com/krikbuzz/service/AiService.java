package com.krikbuzz.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.entity.AiCommentary;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Match;
import com.krikbuzz.dto.MatchDto;
import com.krikbuzz.repository.AiCommentaryRepository;
import com.krikbuzz.repository.BallRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

@Service
public class AiService {

    public static final String INSUFFICIENT_DATA_MSG = "I don't have enough match data to answer that question.";

    private static final Pattern ABUSIVE_PATTERN = Pattern.compile(
            "(?i)\\b(fuck|shit|bitch|asshole|bastard|idiot|moron|stupid|dick|cock|pussy|whore|slut|cunt|kill yourself|die|hate you|racist|scam|spam)\\b"
    );

    private final AiCommentaryRepository aiCommentaryRepository;
    private final BallRepository ballRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    private final String provider;
    private final String geminiApiKey;
    private final String geminiModel;
    private final String groqApiKey;
    private final String groqModel;

    public AiService(
            AiCommentaryRepository aiCommentaryRepository,
            BallRepository ballRepository,
            ObjectMapper objectMapper,
            @Value("${app.ai.provider:gemini}") String provider,
            @Value("${app.ai.gemini-api-key:}") String geminiApiKey,
            @Value("${app.ai.gemini-model:gemini-2.0-flash}") String geminiModel,
            @Value("${app.ai.groq-api-key:}") String groqApiKey,
            @Value("${app.ai.groq-model:llama-3.1-8b-instant}") String groqModel) {
        this.aiCommentaryRepository = aiCommentaryRepository;
        this.ballRepository = ballRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
        this.provider = provider;
        this.geminiApiKey = geminiApiKey != null ? geminiApiKey.trim() : "";
        this.geminiModel = geminiModel;
        this.groqApiKey = groqApiKey != null ? groqApiKey.trim() : "";
        this.groqModel = groqModel;
    }

    public String buildFallbackCommentary(Ball ball) {
        String prefix = ball.getOverNumber() + "." + ball.getBallNumber() + " ";
        if (ball.isWicket()) {
            return prefix + "OUT! " + ball.getBowlerName() + " dismisses " + ball.getBatsmanName()
                    + " (" + (ball.getWicketType() != null ? ball.getWicketType() : "WICKET") + "). Score: "
                    + ball.getTotalRuns() + "/" + ball.getTotalWickets() + ".";
        }
        if (ball.getExtraType() != Ball.ExtraType.NONE) {
            return prefix + ball.getExtraType().name().replace('_', ' ') + " bowled by "
                    + ball.getBowlerName() + ", " + (ball.getRuns() + ball.getExtras())
                    + " run(s) added. Score: " + ball.getTotalRuns() + "/" + ball.getTotalWickets() + ".";
        }
        if (ball.getRuns() == 6) {
            return prefix + "SIX! " + ball.getBatsmanName() + " launches " + ball.getBowlerName()
                    + " over the ropes! Score: " + ball.getTotalRuns() + "/" + ball.getTotalWickets() + ".";
        }
        if (ball.getRuns() == 4) {
            return prefix + "FOUR! Crisp boundary by " + ball.getBatsmanName() + " off "
                    + ball.getBowlerName() + ". Score: " + ball.getTotalRuns() + "/" + ball.getTotalWickets() + ".";
        }
        if (ball.getRuns() == 0) {
            return prefix + "Dot ball. Tidy delivery from " + ball.getBowlerName() + " to "
                    + ball.getBatsmanName() + ".";
        }
        return prefix + ball.getBatsmanName() + " takes " + ball.getRuns() + " run"
                + (ball.getRuns() > 1 ? "s" : "") + " off " + ball.getBowlerName() + ".";
    }

    public void generateAndStoreCommentaryAsync(Match match, Ball ball, String fallbackText) {
        executor.submit(() -> {
            String usedProvider = "fallback";
            String text = fallbackText;
            try {
                if (hasExternalAiKey()) {
                    String prompt = String.format(
                            "Write ONE short, vivid cricket commentary sentence (max 22 words) using ONLY this ball data. " +
                            "Do NOT invent any other stats, players, or numbers.\n" +
                            "Ball: %d.%d, Batsman: %s, Bowler: %s, Runs: %d, Extras: %d (%s), Wicket: %s (%s), Score: %d/%d.",
                            ball.getOverNumber(), ball.getBallNumber(), ball.getBatsmanName(), ball.getBowlerName(),
                            ball.getRuns(), ball.getExtras(), ball.getExtraType().name(),
                            ball.isWicket(), ball.getWicketType(), ball.getTotalRuns(), ball.getTotalWickets()
                    );
                    String aiResp = callLlm(prompt);
                    if (aiResp != null && !aiResp.isBlank()) {
                        text = aiResp.trim().replaceAll("\\s+", " ");
                        if (text.length() > 480) text = text.substring(0, 480);
                        usedProvider = activeProviderName();
                    }
                }
            } catch (Exception ignored) {
                text = fallbackText;
                usedProvider = "fallback";
            }

            try {
                AiCommentary ac = new AiCommentary();
                ac.setMatch(match);
                ac.setBall(ball);
                ac.setBallSeq(ball.getSeq());
                ac.setProvider(usedProvider);
                ac.setCommentaryText(text);
                aiCommentaryRepository.save(ac);
            } catch (Exception ignored) {
            }
        });
    }

    public boolean isAbusive(String message) {
        if (message == null || message.isBlank()) return false;
        if (ABUSIVE_PATTERN.matcher(message).find()) {
            return true;
        }
        if (hasExternalAiKey()) {
            try {
                String prompt = "You are a strict chat moderator for a sports app. " +
                        "Reply with ONLY 'ALLOW' or 'BLOCK'. Block hate speech, slurs, profanity, harassment, or spam.\n" +
                        "Message: \"" + message.replace("\"", "'") + "\"";
                String resp = callLlm(prompt);
                if (resp != null && resp.trim().toUpperCase().contains("BLOCK")) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public String askMatch(Match match, String question) {
        if (question == null || question.isBlank()) {
            return INSUFFICIENT_DATA_MSG;
        }
        List<Ball> balls = ballRepository.findByMatchIdOrderBySeqAsc(match.getId());
        MatchStats stats = computeStats(match, balls);

        if (hasExternalAiKey()) {
            try {
                String prompt = "You are 'Ask the Match', a cricket match assistant. " +
                        "Answer the user's question using ONLY the MATCH_DATA below. " +
                        "Never invent, guess, or extrapolate any number, player, or event. " +
                        "If the answer is not explicitly supported by MATCH_DATA, reply with the exact sentence:\n" +
                        INSUFFICIENT_DATA_MSG + "\n\n" +
                        "MATCH_DATA:\n" + stats.toContextString() + "\n\n" +
                        "Question: " + question;
                String resp = callLlm(prompt);
                if (resp != null && !resp.isBlank()) {
                    return resp.trim();
                }
            } catch (Exception ignored) {
            }
        }

        return answerDeterministically(match, stats, balls, question);
    }

    private String answerDeterministically(Match match, MatchStats stats, List<Ball> balls, String question) {
        String q = question.toLowerCase(Locale.ROOT);
        MatchDto dto = MatchDto.from(match);

        if (q.contains("top scorer") || q.contains("highest scorer") || q.contains("most runs")) {
            if (stats.topScorer == null) return INSUFFICIENT_DATA_MSG;
            return stats.topScorer + " is the top scorer with " + stats.topScorerRuns + " runs (" + stats.topScorerBalls + " balls).";
        }
        if (q.contains("top bowler") || q.contains("most wickets") || q.contains("best bowler")) {
            if (stats.topBowler == null) return INSUFFICIENT_DATA_MSG;
            return stats.topBowler + " leads the bowling with " + stats.topBowlerWickets + " wicket(s).";
        }
        if (q.contains("current score") || q.contains("score") && !q.contains("top scorer")) {
            return dto.battingTeam().shortName() + " are " + dto.totalRuns() + "/" + dto.wickets()
                    + " in " + dto.overs() + " overs (Innings " + dto.currentInnings() + ").";
        }
        if (q.contains("wicket")) {
            return dto.wickets() + " wicket(s) have fallen in the current innings (" + dto.battingTeam().shortName()
                    + " " + dto.totalRuns() + "/" + dto.wickets() + ").";
        }
        if (q.contains("required run rate") || q.contains("rrr")) {
            if (dto.requiredRunRate() == null) return INSUFFICIENT_DATA_MSG;
            return "The required run rate is " + dto.requiredRunRate() + ".";
        }
        if (q.contains("run rate") || q.contains("crr")) {
            return "The current run rate is " + dto.runRate() + " runs per over.";
        }
        if (q.contains("runs required") || q.contains("need") || q.contains("target")) {
            if (dto.targetScore() == null) return INSUFFICIENT_DATA_MSG;
            int needed = Math.max(0, dto.targetScore() - dto.totalRuns());
            return dto.battingTeam().shortName() + " need " + needed + " more run(s) to reach the target of " + dto.targetScore() + ".";
        }
        if (q.contains("leading") || q.contains("winning") || q.contains("ahead")) {
            if (balls.isEmpty()) return INSUFFICIENT_DATA_MSG;
            if (dto.currentInnings() == 1) {
                return dto.battingTeam().name() + " are batting first at " + dto.totalRuns() + "/" + dto.wickets() + " after " + dto.overs() + " overs.";
            }
            if (dto.targetScore() != null) {
                int needed = dto.targetScore() - dto.totalRuns();
                if (needed <= 0) {
                    return dto.team2().name() + " have chased down the target of " + dto.targetScore() + ".";
                }
                return dto.team2().name() + " are at " + dto.totalRuns() + "/" + dto.wickets() + " chasing " + dto.targetScore() + " (" + needed + " runs needed).";
            }
        }
        if (q.contains("batsman") || q.contains("batting") || q.contains("crease")) {
            if (dto.currentBatsman() == null) return INSUFFICIENT_DATA_MSG;
            return dto.currentBatsman() + " and " + dto.currentNonStriker() + " are currently at the crease for " + dto.battingTeam().shortName() + ".";
        }
        if (q.contains("bowler") || q.contains("bowling")) {
            if (dto.currentBowler() == null) return INSUFFICIENT_DATA_MSG;
            return dto.currentBowler() + " is currently bowling for " + dto.bowlingTeam().shortName() + ".";
        }
        if (q.contains("venue") || q.contains("where is") || q.contains("which stadium") || q.contains("played at")) {
            return "The match is being played at " + dto.venue() + ".";
        }
        if (q.contains("status") || q.contains("result")) {
            return "Match status: " + dto.status() + (dto.resultSummary() != null ? " — " + dto.resultSummary() : ".");
        }

        return INSUFFICIENT_DATA_MSG;
    }

    private MatchStats computeStats(Match match, List<Ball> balls) {
        Map<String, Integer> batRuns = new HashMap<>();
        Map<String, Integer> batBalls = new HashMap<>();
        Map<String, Integer> bowlWickets = new HashMap<>();

        for (Ball b : balls) {
            batRuns.merge(b.getBatsmanName(), b.getRuns(), Integer::sum);
            if (b.isLegal()) {
                batBalls.merge(b.getBatsmanName(), 1, Integer::sum);
            }
            if (b.isWicket()) {
                bowlWickets.merge(b.getBowlerName(), 1, Integer::sum);
            }
        }

        String topScorer = null;
        int topScorerRuns = -1;
        int topScorerBalls = 0;
        for (var e : batRuns.entrySet()) {
            if (e.getValue() > topScorerRuns) {
                topScorerRuns = e.getValue();
                topScorer = e.getKey();
                topScorerBalls = batBalls.getOrDefault(topScorer, 0);
            }
        }

        String topBowler = null;
        int topBowlerWickets = 0;
        for (var e : bowlWickets.entrySet()) {
            if (e.getValue() > topBowlerWickets) {
                topBowlerWickets = e.getValue();
                topBowler = e.getKey();
            }
        }

        return new MatchStats(match, balls.size(), topScorer, Math.max(0, topScorerRuns), topScorerBalls, topBowler, topBowlerWickets);
    }

    private record MatchStats(
            Match match,
            int totalBallsRecorded,
            String topScorer,
            int topScorerRuns,
            int topScorerBalls,
            String topBowler,
            int topBowlerWickets
    ) {
        String toContextString() {
            MatchDto d = MatchDto.from(match);
            return "Title: " + d.title() + "\n" +
                    "Venue: " + d.venue() + "\n" +
                    "Status: " + d.status() + "\n" +
                    "Innings: " + d.currentInnings() + " of " + d.totalOvers() + " overs\n" +
                    "Team1 (" + d.team1().shortName() + "): " + d.team1Runs() + "/" + d.team1Wickets() + " (" + d.team1Overs() + " ov)\n" +
                    "Team2 (" + d.team2().shortName() + "): " + d.team2Runs() + "/" + d.team2Wickets() + " (" + d.team2Overs() + " ov)\n" +
                    "Batting Team: " + d.battingTeam().name() + " | Current Score: " + d.totalRuns() + "/" + d.wickets() + " (" + d.overs() + " ov), CRR: " + d.runRate() + "\n" +
                    "Target: " + (d.targetScore() != null ? d.targetScore() : "N/A") + " | RRR: " + (d.requiredRunRate() != null ? d.requiredRunRate() : "N/A") + "\n" +
                    "Current Batsman: " + d.currentBatsman() + ", Non-striker: " + d.currentNonStriker() + ", Bowler: " + d.currentBowler() + "\n" +
                    "Top Scorer: " + (topScorer != null ? topScorer + " (" + topScorerRuns + " runs, " + topScorerBalls + " balls)" : "None yet") + "\n" +
                    "Top Bowler: " + (topBowler != null ? topBowler + " (" + topBowlerWickets + " wickets)" : "None yet") + "\n" +
                    "Balls Recorded: " + totalBallsRecorded;
        }
    }

    private boolean hasExternalAiKey() {
        if ("groq".equalsIgnoreCase(provider) && !groqApiKey.isEmpty()) return true;
        if (!geminiApiKey.isEmpty()) return true;
        return !groqApiKey.isEmpty();
    }

    private String activeProviderName() {
        if ("groq".equalsIgnoreCase(provider) && !groqApiKey.isEmpty()) return "groq";
        if (!geminiApiKey.isEmpty()) return "gemini";
        if (!groqApiKey.isEmpty()) return "groq";
        return "fallback";
    }

    private String callLlm(String prompt) throws Exception {
        if ("groq".equalsIgnoreCase(provider) && !groqApiKey.isEmpty()) {
            return callGroq(prompt);
        }
        if (!geminiApiKey.isEmpty()) {
            return callGemini(prompt);
        }
        if (!groqApiKey.isEmpty()) {
            return callGroq(prompt);
        }
        return null;
    }

    private String callGemini(String prompt) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent?key=" + geminiApiKey;
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
        );
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 200 && res.statusCode() < 300) {
            JsonNode root = objectMapper.readTree(res.body());
            JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            if (!textNode.isMissingNode()) {
                return textNode.asText();
            }
        }
        return null;
    }

    private String callGroq(String prompt) throws Exception {
        String url = "https://api.groq.com/openai/v1/chat/completions";
        Map<String, Object> body = Map.of(
                "model", groqModel,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "temperature", 0.2,
                "max_tokens", 120
        );
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + groqApiKey)
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 200 && res.statusCode() < 300) {
            JsonNode root = objectMapper.readTree(res.body());
            JsonNode textNode = root.path("choices").path(0).path("message").path("content");
            if (!textNode.isMissingNode()) {
                return textNode.asText();
            }
        }
        return null;
    }
}
