package com.krikbuzz;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.service.MatchService;
import com.krikbuzz.service.MatchSimulatorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class KrikbuzzIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MatchService matchService;

    @Autowired
    private MatchSimulatorService simulatorService;

    @BeforeEach
    void resetDemo() {
        matchService.resetMatch("demo");
    }

    private String login(String email, String password) throws Exception {
        String body = String.format("{\"email\":\"%s\",\"password\":\"%s\"}", email, password);
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void healthEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void authAndRoleBasedAccessControl() throws Exception {
        String uniqueEmail = "newfan" + System.nanoTime() + "@krikbuzz.live";
        String signupBody = String.format("{\"email\":\"%s\",\"password\":\"secret123\",\"name\":\"New Fan\"}", uniqueEmail);

        MvcResult signupRes = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("FAN"))
                .andReturn();
        String fanToken = objectMapper.readTree(signupRes.getResponse().getContentAsString()).get("token").asText();

        // Fan cannot trigger admin simulation or admin endpoints
        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isForbidden());

        // Admin can trigger simulation and access admin endpoints
        String adminToken = login("admin@krikbuzz.live", "admin123");
        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"step\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ball.seq").value(1));

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void ballSequenceReplayAndPredictionLifecycle() throws Exception {
        String fanToken = login("fan@krikbuzz.live", "fan123");

        // Submit prediction for innings 1, over 1 BEFORE over 1 starts
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"6-10\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bucket").value("6-10"));

        // Duplicate prediction for same over must be rejected
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"0-5\"}"))
                .andExpect(status().isConflict());

        // Simulate at least 6 legal balls to finish over 1
        int legalCount = 0;
        int safety = 0;
        while (legalCount < 6 && safety < 25) {
            var b = simulatorService.simulateNextBall("demo");
            if (b != null && b.legal()) legalCount++;
            safety++;
        }
        assertEquals(6, legalCount);

        // Over 1 is now locked/completed
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"innings\":1,\"over\":1,\"bucket\":\"0-5\"}"))
                .andExpect(status().isConflict());

        // Replay endpoint since=2 returns balls strictly after seq 2
        mockMvc.perform(get("/api/matches/demo/balls?since=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls[0].seq").value(3));

        // Leaderboard has scored the fan's prediction
        mockMvc.perform(get("/api/matches/demo/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userName").value("Cricket Fan"))
                .andExpect(jsonPath("$[0].totalPredictions").value(1));
    }

    @Test
    void chatModerationAndRateLimit() throws Exception {
        String fanToken = login("fan@krikbuzz.live", "fan123");

        // Abusive message -> 422
        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"You are an idiot\"}"))
                .andExpect(status().isUnprocessableEntity());

        // 5 valid messages succeed, 6th within 10s -> 429
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/matches/demo/chat")
                            .header("Authorization", "Bearer " + fanToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"text\":\"Go India #" + i + "\"}"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Message 6\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void askTheMatchGroundedAnswersAndRefusal() throws Exception {
        String fanToken = login("fan@krikbuzz.live", "fan123");
        simulatorService.simulateNextBall("demo");

        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is the current score?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isNotEmpty());

        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"What is the stadium ticket price?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("I don't have enough match data to answer that question."));
    }

    @Test
    void webSocketReplaysMissedBallsAndStreamsLive() throws Exception {
        simulatorService.simulateNextBall("demo"); // seq 1
        simulatorService.simulateNextBall("demo"); // seq 2

        List<JsonNode> received = new CopyOnWriteArrayList<>();
        CompletableFuture<Void> gotReplay = new CompletableFuture<>();
        CompletableFuture<Void> gotLive = new CompletableFuture<>();

        HttpClient client = HttpClient.newHttpClient();
        WebSocket ws = client.newWebSocketBuilder()
                .buildAsync(URI.create("ws://localhost:" + port + "/ws?matchId=demo&since=1"), new WebSocket.Listener() {
                    final StringBuilder buf = new StringBuilder();

                    @Override
                    public java.util.concurrent.CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        buf.append(data);
                        if (last) {
                            try {
                                JsonNode node = objectMapper.readTree(buf.toString());
                                buf.setLength(0);
                                if ("ball".equals(node.path("type").asText())) {
                                    received.add(node);
                                    if (node.path("seq").asInt() == 2) gotReplay.complete(null);
                                    if (node.path("seq").asInt() == 3) gotLive.complete(null);
                                }
                            } catch (Exception ignored) {
                            }
                        }
                        return WebSocket.Listener.super.onText(webSocket, data, last);
                    }
                })
                .get(5, TimeUnit.SECONDS);

        gotReplay.get(3, TimeUnit.SECONDS);
        simulatorService.simulateNextBall("demo"); // seq 3
        gotLive.get(2, TimeUnit.SECONDS);

        ws.sendClose(WebSocket.NORMAL_CLOSURE, "done");

        assertEquals(2, received.size());
        assertEquals(2, received.get(0).get("seq").asInt());
        assertEquals(3, received.get(1).get("seq").asInt());
    }
}
