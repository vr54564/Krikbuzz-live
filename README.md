# Krikbuzz Live — AI-Powered Live Cricket Match Centre

A full-stack, real-time cricket match centre built with **React + Vite + Tailwind CSS**, **Java 21 + Spring Boot 3**, **MySQL**, **native WebSockets**, and **Gemini / Groq AI**.

## Features

- **Live Scoreboard & Ball-by-Ball Commentary**: Real-time score updates, run rate, target, required run rate, current striker/non-striker/bowler, and an over-by-over runs bar chart.
- **Automatic Match Simulator (`demo` match)**: Generates a realistic cricket delivery every 3 seconds, persists every ball with an increasing `seq` in MySQL, and automatically loops when completed.
- **Ordered WebSocket Replay (`/ws?matchId={id}&since={seq}`)**: Reconnecting clients send their last received `seq` and receive all missed balls in ascending order before live deliveries resume, with zero duplicates.
- **Over Predictions & Live Leaderboard**: Fans predict `0-5`, `6-10`, or `11+` runs before an over starts. Predictions lock once the over begins and are scored automatically when the over finishes (`10` pts exact, `3` pts adjacent).
- **Live Fan Chat**: Real-time per-match chat with rate limiting (`5` messages per `10` seconds, HTTP `429`) and AI + rule-based moderation (HTTP `422` for abusive content).
- **AI Commentary & Ask the Match**: Grounded AI commentary per ball (non-blocking, with automatic fallback) and an "Ask the Match" Q&A assistant that answers strictly from stored match data and refuses unanswerable queries.
- **Authentication & Role-Based Access Control**: JWT authentication with `FAN` and `ADMIN` roles enforced on the backend.
- **Admin Dashboard**: Manage users, create matches, start/stop/step/reset simulations, and monitor balls, chat, and leaderboard.

## Technology Stack

- **Frontend**: React 18, Vite, Tailwind CSS v4, Axios, React Router, Recharts, Lucide Icons, native WebSocket
- **Backend**: Java 21, Spring Boot 3.4, Spring Security (JWT + BCrypt), Spring Data JPA, Spring WebSocket
- **Database**: MySQL 8 (H2 in MySQL mode for automated test suite)
- **AI**: Google Gemini API or Groq API (with deterministic grounded fallback)

## Project Structure

```text
krikbuzz-live/
├── backend/          # Spring Boot API, WebSocket hub, Simulator, AI & JPA entities
├── frontend/         # React + Vite + Tailwind CSS client
├── .env.example      # Environment variable template
└── README.md         # Setup & architecture documentation
```

## Database Setup (MySQL)

1. Ensure MySQL 8+ is running on `localhost:3306`.
2. Update `DB_USERNAME` and `DB_PASSWORD` in your environment (or `backend/src/main/resources/application.yml`). The database `krikbuzz_live` is created automatically on startup (`createDatabaseIfNotExist=true`), and Hibernate generates all 8 tables (`users`, `teams`, `players`, `matches`, `balls`, `predictions`, `chat_messages`, `ai_commentary`).

## How to Run

### 1. Backend
```bash
cd backend
mvn spring-boot:run
```
Backend runs on `http://localhost:8080` (health check: `GET /api/health`).

### 2. Frontend
```bash
cd frontend
npm install
npm run dev
```
Frontend runs on `http://localhost:5173`.

## Running Tests

```bash
cd backend
mvn test
```

## Demo Login Credentials

- **Admin**: `admin@krikbuzz.live` / `admin123`
- **Fan**: `fan@krikbuzz.live` / `fan123`
