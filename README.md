# SmartLoad Optimization API

A Spring Boot service to optimize truck loads by maximizing revenue while respecting constraints.

## Tech Stack
- **Languages**: Java 21 
- **Framework**: Spring Boot 3.3.4
- **Build Tool**: Gradle
- **Caching**: Caffeine
- **Containerization**: Docker

## Project Structure
- `src/main/java/`: Source code
- `src/test/java/`: Unit tests 
- `Dockerfile`: Multi-stage build using Gradle and OpenJDK 21
- `docker-compose.yml`: Simple container orchestration

## How to run

1. **Clone/Navigate to folder**:
   ```bash
   cd smartload-optimizer
   ```

2. **Run with Docker Compose**:
   ```bash
   docker compose up --build
   ```
   The service will start on port `8080`.

## API Usage

### Endpoint
`POST /api/v1/load-optimizer/optimize`

### Example Request
```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
-H "Content-Type: application/json" \
-d '{
  "truck": {
    "id": "truck-123",
    "max_weight_lbs": 44000,
    "max_volume_cuft": 3000
  },
  "orders": [
    {
      "id": "ord-001",
      "payout_cents": 250000,
      "weight_lbs": 18000,
      "volume_cuft": 1200,
      "origin": "Los Angeles, CA",
      "destination": "Dallas, TX",
      "pickup_date": "2025-12-05",
      "delivery_date": "2025-12-09",
      "is_hazmat": false
    },
    {
      "id": "ord-002",
      "payout_cents": 180000,
      "weight_lbs": 12000,
      "volume_cuft": 900,
      "origin": "Los Angeles, CA",
      "destination": "Dallas, TX",
      "pickup_date": "2025-12-04",
      "delivery_date": "2025-12-10",
      "is_hazmat": false
    }
  ]
}'
```

## Features Implemented
- **Backtracking Algorithm**: Uses recursive search with pruning (Branch & Bound) to find optimal load.
- **Constraints**: 
  - Weight & Volume limits
  - Time Window compatibility
  - Hazmat isolation
  - Origin/Destination matching
- **Caching**: Uses Caffeine to cache results for 10 minutes (Bonus).
- **Performance**: Optimized for N=22 orders (< 2 seconds).
- **Scalability**: Virtual Threads enabled.

