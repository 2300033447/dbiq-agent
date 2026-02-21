# DBIQ Agents – Smart Snowflake Performance Monitor & Query Optimizer

An AI-driven full-stack system that monitors Snowflake performance in near real-time, detects inefficient queries, alerts the team, and provides an AI assistant to auto-rectify and optimize user queries with safety guardrails.

## Features Included
- **Built-in Snowflake Simulator:** Generates mock Snowflake metrics, spill alerts, and query events without needing valid Snowflake credentials.
- **WebSocket Live Updates:** The Dashboard features a live incident feed broadcasting real-time anomalies.
- **AI Query Analyzer:** A regex & rule-based pseudo-AI that detects destructive queries, missing commas, invalid cross joins, and suggests optimizations (e.g., removing `SELECT *`).
- **Safety Guardrails:** Safe preview features that block destructive queries (DROP, TRUNCATE, etc.) from accidental execution.
- **Premium Dark UI:** Designed using Tailwind CSS and Vite React to feel modern, sleek, and highly dynamic.

## Tech Stack
- **Backend:** Java 24, Spring Boot 3.4, Spring Data JPA, Spring Security (JWT), WebSockets.
- **Database:** MySQL 8.0 (Dockerized) with Flyway migrations.
- **Frontend:** React + Vite, Tailwind CSS, Recharts, Lucide React icons.

## How to Run

### 1. Start the Database (MySQL)
Ensure Docker Desktop is running, then start the MySQL container:
```bash
docker-compose up -d
```
> This starts MySQL on port 3306. Flyway will automatically run the schema and seed scripts when the backend boots.

### 2. Start the Backend API
Navigate to the `backend` folder and run the Spring Boot app using the Maven wrapper.
*(Ensure you have JDK 24 or newer installed, or the maven compiler might fall back depending on your local config. The POM is set to 24)*
```bash
cd backend
# On Windows
.\mvnw.cmd spring-boot:run

# On Mac/Linux
./mvnw spring-boot:run
```
> The API will run on `http://localhost:8080`.

### 3. Start the Frontend App
Open a new terminal, navigate to the `frontend` directory, install dependencies, and start the Vite dev server.
```bash
cd frontend
npm install
npm run dev
```
> The frontend runs on `http://localhost:5173`. Any API calls are automatically proxied to `localhost:8080`.

## Testing the Application
1. **Login:** Navigate to `http://localhost:5173/login`.
   - **Email:** `admin@dbiq.com`
   - **Password:** `admin`
2. **Dashboard:** Observe the live incident feed. The simulator service automatically fires an Incident every ~30 seconds. WebSockets push this to the UI without refreshing.
3. **Query Analyzer:**
   - Go to the Analyzer page.
   - Paste a messy or dangerous SQL string: 
     ```sql
     SELECT * FROM sales a CROSS JOIN users b; DROP TABLE metrics;
     ```
   - Click **Optimize** or **Rectify Mistakes**. Notice the risk flags detect `DESTRUCTIVE` operations and cross-join explosions.
   - The "Execute" button will safely be disabled by the application's guardrails.
