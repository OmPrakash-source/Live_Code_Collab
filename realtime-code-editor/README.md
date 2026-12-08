# Real-Time Collaborative Code Editor (Spring Boot + MySQL / PostgreSQL)

## Tech Stack
- **Backend:** Java 21 + Spring Boot 4.2.0 (`webmvc`, `websocket`, `data-jpa`, `restclient`, `validation`)
- **Real-Time Communication:** STOMP over SockJS WebSockets
- **Database:** MySQL (default) or PostgreSQL (`postgres` profile)
- **Compiler API:** Judge0 via RapidAPI
- **Frontend:** HTML, CSS, Vanilla JS + Monaco Editor

## Project Architecture (Easy to Explain)
1. **Models (`model/`):**
   - `Room`: Stores `roomId`, `language`, `codeA`, `codeB`, `createdAt`, `lastUpdated`.
   - `UserSession`: Tracks active WebSocket sessions per room.
   - `ChatMessage`: Stores room chat history.
2. **Repositories (`repository/`):**
   - Pure Spring Data JPA interfaces (`RoomRepository`, `UserSessionRepository`, `ChatMessageRepository`) with zero complex SQL.
3. **Services (`service/`):**
   - `RoomService`: Buffers rapid keystrokes in memory and saves to DB after 3 seconds of inactivity (debouncing) to keep database load low.
   - `CleanupScheduler`: Runs every 5 minutes and automatically deletes rooms (along with their chats and sessions) if **no users are in the room (after 2-min refresh grace)** OR **the room is older than 6 hours**.
   - `Judge0Service`: Encodes code in Base64, sends it to Judge0, and decodes `stdout` / `stderr`.

## How to Run Locally
1. Copy `.env` to `.env` in the root folder and fill in your `DB_PASSWORD` and `JUDGE0_API_KEY` (`.env` is automatically loaded at startup and ignored by Git).
2. Run with **MySQL (default)**:
   ```bash
   mvn spring-boot:run
   ```
3. Or run with **PostgreSQL**:
   ```bash
   mvn spring-boot:run -Dspring-boot.run.profiles=postgres
   ```
4. Open `http://localhost:4000` in your browser.

## How to Deploy (Render / Railway / Docker)
A production `Dockerfile` is included in the root folder:
1. Push this project to GitHub (`.env` will stay excluded automatically via `../.gitignore`).
2. Create a new **Web Service** on Render/Railway pointing to your repo (Runtime: **Docker**).
3. Add environment variables in your hosting dashboard:
   - `DB_URL` (your cloud MySQL or PostgreSQL JDBC URL)
   - `DB_USERNAME`
   - `DB_PASSWORD`
   - `JUDGE0_API_KEY`
   - `SPRING_PROFILES_ACTIVE=postgres` (only if using PostgreSQL)
