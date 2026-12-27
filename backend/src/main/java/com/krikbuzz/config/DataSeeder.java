package com.krikbuzz.config;

import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Player;
import com.krikbuzz.entity.Team;
import com.krikbuzz.entity.User;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PlayerRepository;
import com.krikbuzz.repository.TeamRepository;
import com.krikbuzz.repository.UserRepository;
import com.krikbuzz.service.MatchService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final MatchRepository matchRepository;
    private final MatchService matchService;
    private final PasswordEncoder passwordEncoder;

    @org.springframework.beans.factory.annotation.Value("${app.seed-demo-users:true}")
    private boolean seedDemoUsers;

    @org.springframework.beans.factory.annotation.Value("${app.seed-admin-email:}")
    private String seedAdminEmail;

    @org.springframework.beans.factory.annotation.Value("${app.seed-admin-password:}")
    private String seedAdminPassword;

    public DataSeeder(
            UserRepository userRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            MatchRepository matchRepository,
            MatchService matchService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.matchRepository = matchRepository;
        this.matchService = matchService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        Team ind = seedTeam("India", "IND", "https://api.dicebear.com/9.x/initials/svg?seed=IND&backgroundColor=1d4ed8", "#1d4ed8",
                List.of(
                        new PlayerSeed("Rohit Sharma", Player.PlayerRole.BATSMAN, 1),
                        new PlayerSeed("Yashasvi Jaiswal", Player.PlayerRole.BATSMAN, 2),
                        new PlayerSeed("Virat Kohli", Player.PlayerRole.BATSMAN, 3),
                        new PlayerSeed("Suryakumar Yadav", Player.PlayerRole.BATSMAN, 4),
                        new PlayerSeed("Rishabh Pant", Player.PlayerRole.WICKET_KEEPER, 5),
                        new PlayerSeed("Hardik Pandya", Player.PlayerRole.ALL_ROUNDER, 6),
                        new PlayerSeed("Ravindra Jadeja", Player.PlayerRole.ALL_ROUNDER, 7),
                        new PlayerSeed("Axar Patel", Player.PlayerRole.ALL_ROUNDER, 8),
                        new PlayerSeed("Kuldeep Yadav", Player.PlayerRole.BOWLER, 9),
                        new PlayerSeed("Arshdeep Singh", Player.PlayerRole.BOWLER, 10),
                        new PlayerSeed("Jasprit Bumrah", Player.PlayerRole.BOWLER, 11)
                ));

        Team aus = seedTeam("Australia", "AUS", "https://api.dicebear.com/9.x/initials/svg?seed=AUS&backgroundColor=eab308", "#ca8a04",
                List.of(
                        new PlayerSeed("Travis Head", Player.PlayerRole.BATSMAN, 1),
                        new PlayerSeed("Mitchell Marsh", Player.PlayerRole.ALL_ROUNDER, 2),
                        new PlayerSeed("Steve Smith", Player.PlayerRole.BATSMAN, 3),
                        new PlayerSeed("Glenn Maxwell", Player.PlayerRole.ALL_ROUNDER, 4),
                        new PlayerSeed("Josh Inglis", Player.PlayerRole.WICKET_KEEPER, 5),
                        new PlayerSeed("Marcus Stoinis", Player.PlayerRole.ALL_ROUNDER, 6),
                        new PlayerSeed("Tim David", Player.PlayerRole.BATSMAN, 7),
                        new PlayerSeed("Pat Cummins", Player.PlayerRole.BOWLER, 8),
                        new PlayerSeed("Mitchell Starc", Player.PlayerRole.BOWLER, 9),
                        new PlayerSeed("Adam Zampa", Player.PlayerRole.BOWLER, 10),
                        new PlayerSeed("Josh Hazlewood", Player.PlayerRole.BOWLER, 11)
                ));

        Team eng = seedTeam("England", "ENG", "https://api.dicebear.com/9.x/initials/svg?seed=ENG&backgroundColor=dc2626", "#dc2626",
                List.of(
                        new PlayerSeed("Phil Salt", Player.PlayerRole.WICKET_KEEPER, 1),
                        new PlayerSeed("Jos Buttler", Player.PlayerRole.BATSMAN, 2),
                        new PlayerSeed("Will Jacks", Player.PlayerRole.ALL_ROUNDER, 3),
                        new PlayerSeed("Harry Brook", Player.PlayerRole.BATSMAN, 4),
                        new PlayerSeed("Liam Livingstone", Player.PlayerRole.ALL_ROUNDER, 5),
                        new PlayerSeed("Sam Curran", Player.PlayerRole.ALL_ROUNDER, 6),
                        new PlayerSeed("Jofra Archer", Player.PlayerRole.BOWLER, 7),
                        new PlayerSeed("Adil Rashid", Player.PlayerRole.BOWLER, 8),
                        new PlayerSeed("Mark Wood", Player.PlayerRole.BOWLER, 9)
                ));

        if (!matchRepository.existsById("demo")) {
            Match demo = new Match();
            demo.setId("demo");
            demo.setTitle("IND vs AUS — Live T5 Showcase");
            demo.setFormat("T5");
            demo.setVenue("Wankhede Stadium, Mumbai");
            demo.setStatus(Match.MatchStatus.LIVE);
            demo.setTeam1(ind);
            demo.setTeam2(aus);
            demo.setBattingTeam(ind);
            demo.setBowlingTeam(aus);
            demo.setTotalOvers(5);
            demo.setCurrentInnings(1);
            demo.setSimulationActive(true);
            matchService.assignInitialPlayers(demo, ind, aus);
            matchRepository.save(demo);
        }

        if (!matchRepository.existsById("ind-eng-t20")) {
            Match m2 = new Match();
            m2.setId("ind-eng-t20");
            m2.setTitle("IND vs ENG — International T20");
            m2.setFormat("T20");
            m2.setVenue("Narendra Modi Stadium, Ahmedabad");
            m2.setStatus(Match.MatchStatus.UPCOMING);
            m2.setTeam1(ind);
            m2.setTeam2(eng);
            m2.setBattingTeam(ind);
            m2.setBowlingTeam(eng);
            m2.setTotalOvers(20);
            m2.setCurrentInnings(1);
            m2.setSimulationActive(false);
            matchService.assignInitialPlayers(m2, ind, eng);
            matchRepository.save(m2);
        }
    }

    private void seedUsers() {
        if (seedAdminEmail != null && !seedAdminEmail.isBlank()
                && seedAdminPassword != null && !seedAdminPassword.isBlank()
                && !userRepository.existsByEmailIgnoreCase(seedAdminEmail.trim())) {
            userRepository.save(new User(
                    seedAdminEmail.trim().toLowerCase(),
                    passwordEncoder.encode(seedAdminPassword),
                    "Match Admin",
                    User.Role.ADMIN
            ));
        }

        if (!seedDemoUsers) {
            return;
        }

        if (!userRepository.existsByEmailIgnoreCase("admin@krikbuzz.live")) {
            userRepository.save(new User(
                    "admin@krikbuzz.live",
                    passwordEncoder.encode("admin123"),
                    "Match Admin",
                    User.Role.ADMIN
            ));
        }
        if (!userRepository.existsByEmailIgnoreCase("fan@krikbuzz.live")) {
            userRepository.save(new User(
                    "fan@krikbuzz.live",
                    passwordEncoder.encode("fan123"),
                    "Cricket Fan",
                    User.Role.FAN
            ));
        }
    }

    private Team seedTeam(String name, String shortName, String logo, String color, List<PlayerSeed> players) {
        Team team = teamRepository.findByShortNameIgnoreCase(shortName).orElse(null);
        if (team == null) {
            team = teamRepository.save(new Team(name, shortName, logo, color));
            for (PlayerSeed ps : players) {
                playerRepository.save(new Player(ps.name(), ps.role(), team, ps.order()));
            }
        }
        return team;
    }

    private record PlayerSeed(String name, Player.PlayerRole role, int order) {}
}
