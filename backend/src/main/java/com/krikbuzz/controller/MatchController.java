package com.krikbuzz.controller;

import com.krikbuzz.dto.AdminDtos.SimulateRequest;
import com.krikbuzz.dto.AskDtos.AskRequest;
import com.krikbuzz.dto.AskDtos.AskResponse;
import com.krikbuzz.dto.BallDto;
import com.krikbuzz.dto.ChatDtos.ChatMessageDto;
import com.krikbuzz.dto.ChatDtos.ChatRequest;
import com.krikbuzz.dto.MatchDto;
import com.krikbuzz.dto.PredictionDtos.*;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.User;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.service.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final MatchSimulatorService simulatorService;
    private final PredictionService predictionService;
    private final ChatService chatService;
    private final AiService aiService;
    private final MatchRepository matchRepository;

    public MatchController(
            MatchService matchService,
            MatchSimulatorService simulatorService,
            PredictionService predictionService,
            ChatService chatService,
            AiService aiService,
            MatchRepository matchRepository) {
        this.matchService = matchService;
        this.simulatorService = simulatorService;
        this.predictionService = predictionService;
        this.chatService = chatService;
        this.aiService = aiService;
        this.matchRepository = matchRepository;
    }

    @GetMapping
    public List<MatchDto> listMatches() {
        return matchService.getAllMatches();
    }

    @GetMapping("/{id}")
    public MatchDto getMatch(@PathVariable String id) {
        return matchService.getMatch(id);
    }

    @GetMapping("/{id}/balls")
    public Map<String, Object> getBalls(
            @PathVariable String id,
            @RequestParam(name = "since", defaultValue = "0") int since) {
        List<BallDto> balls = matchService.getBallsSince(id, Math.max(0, since));
        return Map.of("balls", balls);
    }

    @PostMapping("/{id}/predictions")
    public PredictionResponse submitPrediction(
            @PathVariable String id,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PredictionRequest req) {
        return predictionService.submitPrediction(id, user, req);
    }

    @GetMapping("/{id}/predictions/mine")
    public List<PredictionResponse> getMyPredictions(
            @PathVariable String id,
            @AuthenticationPrincipal User user) {
        return predictionService.getUserPredictions(id, user.getId());
    }

    @GetMapping("/{id}/leaderboard")
    public List<LeaderboardEntryDto> getLeaderboard(@PathVariable String id) {
        return predictionService.getLeaderboard(id);
    }

    @GetMapping("/{id}/chat")
    public List<ChatMessageDto> getChat(@PathVariable String id) {
        return chatService.getRecentMessages(id);
    }

    @PostMapping("/{id}/chat")
    public ChatMessageDto postChat(
            @PathVariable String id,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ChatRequest req) {
        return chatService.postMessage(id, user, req);
    }

    @PostMapping("/{id}/ask")
    public AskResponse askMatch(
            @PathVariable String id,
            @Valid @RequestBody AskRequest req) {
        Match match = matchService.getMatchEntity(id);
        return new AskResponse(aiService.askMatch(match, req.question()));
    }

    @PostMapping("/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> simulate(
            @PathVariable String id,
            @RequestBody(required = false) SimulateRequest req) {
        Match match = matchService.getMatchEntity(id);
        String action = (req != null && req.action() != null) ? req.action().toLowerCase() : "step";
        Map<String, Object> res = new LinkedHashMap<>();

        switch (action) {
            case "start" -> {
                match.setSimulationActive(true);
                matchRepository.save(match);
                res.put("match", MatchDto.from(match));
            }
            case "stop" -> {
                match.setSimulationActive(false);
                matchRepository.save(match);
                res.put("match", MatchDto.from(match));
            }
            case "reset" -> {
                MatchDto reset = matchService.resetMatch(id);
                res.put("match", reset);
            }
            default -> {
                BallDto ball = simulatorService.simulateNextBall(id);
                res.put("ball", ball);
                res.put("match", matchService.getMatch(id));
            }
        }
        res.put("action", action);
        return res;
    }
}
