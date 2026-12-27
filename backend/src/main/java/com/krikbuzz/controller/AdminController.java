package com.krikbuzz.controller;

import com.krikbuzz.dto.AdminDtos.CreateMatchRequest;
import com.krikbuzz.dto.AuthDtos.UserDto;
import com.krikbuzz.dto.ChatDtos.ChatMessageDto;
import com.krikbuzz.dto.MatchDto;
import com.krikbuzz.dto.MatchDto.TeamDto;
import com.krikbuzz.dto.PredictionDtos.PredictionResponse;
import com.krikbuzz.repository.PredictionRepository;
import com.krikbuzz.repository.TeamRepository;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.service.ChatService;
import com.krikbuzz.service.MatchService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final PredictionRepository predictionRepository;
    private final MatchService matchService;
    private final ChatService chatService;

    public AdminController(
            UserRepository userRepository,
            TeamRepository teamRepository,
            PredictionRepository predictionRepository,
            MatchService matchService,
            ChatService chatService) {
        this.userRepository = userRepository;
        this.teamRepository = teamRepository;
        this.predictionRepository = predictionRepository;
        this.matchService = matchService;
        this.chatService = chatService;
    }

    @GetMapping("/users")
    public List<UserDto> listUsers() {
        return userRepository.findAll().stream().map(UserDto::from).toList();
    }

    @GetMapping("/teams")
    public List<TeamDto> listTeams() {
        return teamRepository.findAll().stream().map(TeamDto::from).toList();
    }

    @PostMapping("/matches")
    public MatchDto createMatch(@Valid @RequestBody CreateMatchRequest req) {
        return matchService.createMatch(req);
    }

    @GetMapping("/matches/{id}/predictions")
    public List<PredictionResponse> listPredictions(@PathVariable String id) {
        return predictionRepository.findByMatchIdOrderByCreatedAtDesc(id)
                .stream().map(PredictionResponse::from).toList();
    }

    @GetMapping("/matches/{id}/chat")
    public List<ChatMessageDto> listChat(@PathVariable String id) {
        return chatService.getRecentMessages(id);
    }
}
