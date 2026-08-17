# Real-Time Portfolio Risk Analyzer

A Spring Boot service that tracks stock portfolios, pulls **live prices from
a real external API (Finnhub)**, stores price history in a database, and
computes real risk metrics: **volatility, Sharpe ratio, and a
diversification score**.

Built to demonstrate: layered architecture (Controller → Service →
Repository), JPA/Hibernate persistence, external API integration with proper
timeout/error handling, a scheduled background job, and DTO-based REST APIs.

---

## 1. Prerequisites

- **Java 17+** — check with `java -version`
- **Maven** — check with `mvn -version` (or use the included `mvnw` wrapper if you add one; this project assumes Maven is installed)
- **VS Code** with the **Extension Pack for Java** and **Spring Boot Extension Pack** (both free from the VS Code marketplace)
- A free **Finnhub API key** — sign up at https://finnhub.io/register (takes 30 seconds, no credit card)

## 2. Setup

1. Unzip the project and open the folder in VS Code.
2. Set your API key as an environment variable (recommended, keeps the key out of the code):

   **macOS/Linux:**
   ```bash
   export FINNHUB_API_KEY=your_key_here
   ```

   **Windows (PowerShell):**
   ```powershell
   $env:FINNHUB_API_KEY="your_key_here"
   ```

   Alternatively, edit `src/main/resources/application.properties` and replace
   `${FINNHUB_API_KEY:demo}` with your key directly.

3. In VS Code, open `PortfolioRiskAnalyzerApplication.java` and click **Run**
   (or use the terminal: `mvn spring-boot:run`).

4. The app starts on **http://localhost:8080**. The database is a local H2
   file created automatically at `./data/portfoliodb` — no install needed.

## 3. Try it out

**Create a portfolio:**
```bash
curl -X POST http://localhost:8080/api/portfolios \
  -H "Content-Type: application/json" \
  -d '{"name": "My Tech Portfolio"}'
```

**Add a holding (this fetches a live price immediately):**
```bash
curl -X POST http://localhost:8080/api/portfolios/1/holdings \
  -H "Content-Type: application/json" \
  -d '{"ticker": "AAPL", "quantity": 10, "avgCost": 180.50}'
```

**Get the risk report:**
```bash
curl http://localhost:8080/api/portfolios/1/risk
```

**See risk history over time** (builds up as the scheduler runs / you re-call `/risk`):
```bash
curl http://localhost:8080/api/portfolios/1/history
```

You can also browse the H2 database directly at
**http://localhost:8080/h2-console**
(JDBC URL: `jdbc:h2:file:./data/portfoliodb`, user `sa`, blank password).

## 4. How the risk math works

- **Volatility** = standard deviation of daily returns per holding, weighted
  by position size across the portfolio.
- **Sharpe ratio** = (average return − risk-free rate) ÷ volatility — a
  measure of return per unit of risk taken.
- **Diversification score** = `1 − HHI` (Herfindahl-Hirschman Index) of
  position weights. A single-stock portfolio scores 0 (no diversification);
  an evenly-split portfolio across many tickers approaches 1.

Because volatility needs multiple price points over time, the numbers get
more meaningful the longer the scheduler has been running (default: every
15 minutes, configurable in `application.properties`). Call `/holdings`
a few times across a few minutes, or lower `market.refresh.interval-ms`
temporarily while testing.

## 5. Project structure

```
src/main/java/com/example/portfolio/
  entity/       JPA entities (Portfolio, Holding, PriceSnapshot, RiskMetric)
  repository/   Spring Data JPA repositories
  dto/          Request/response DTOs (keeps API contract separate from entities)
  service/      Business logic + the scheduled background job:
                  PortfolioService, MarketDataService, RiskCalculationService,
                  PriceUpdateScheduler (refreshes prices on a timer)
  controller/   REST endpoints
  exception/    Custom exceptions + centralized error handling
  config/       RestTemplate bean with timeouts, PriceCache (simple TTL cache)
```

## 6. Talking points for interviews

- **Why DTOs instead of exposing entities directly?** Keeps the API contract
  stable even if the database schema changes.
- **Why timeouts on RestTemplate?** Without them, one slow external API call
  can hang a server thread indefinitely.
- **Why catch `MarketDataException` per-ticker in the scheduler instead of
  letting one failure stop the whole batch?** Resilience — one bad/delisted
  ticker shouldn't block price updates for everything else.
- **Why store `PriceSnapshot` history instead of just the latest price?**
  Volatility is a statistical measure over time; you can't compute it from a
  single data point.
- **Why cache prices in memory before calling the API?** Free-tier APIs
  rate-limit you (Finnhub free tier = 60 calls/min). A 60-second TTL cache
  means repeated requests for the same ticker don't burn through your quota.
- **Known simplification:** portfolio-level volatility here is a
  value-weighted average of each holding's own volatility, not a full
  covariance-matrix calculation (which would account for how tickers move
  *relative to each other*). Worth mentioning as a "next step" in an
  interview — it shows you understand the limits of your own model.

## 7. Swapping H2 for PostgreSQL (optional, for extra credit)

Add the PostgreSQL driver to `pom.xml`:
```xml
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
```
Then update `application.properties`:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/portfoliodb
spring.datasource.username=postgres
spring.datasource.password=yourpassword
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
```
