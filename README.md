# Trading System

Backend for a simple asset trading platform. Java 21, Spring Boot 3, DynamoDB (single-table design).

## Requirements

- Java 21
- Docker
- Maven 3.9+

## Running

```bash
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

The app creates the `trading` table and seeds 10 assets on first startup.

## Endpoints

### GET /assets

```bash
curl http://localhost:8080/assets
```

### POST /orders

```bash
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user1",
    "assets": [
      {"symbol": "AAPL", "quantity": 10},
      {"symbol": "MSFT", "quantity": 5}
    ]
  }'
```

### GET /portfolio/{userId}

```bash
curl http://localhost:8080/portfolio/user1
```

## Tests

```bash
mvn test
```

## Decisions & trade-offs

- All entities live in a single DynamoDB table with composite pk/sk keys. Simpler infra, though harder to debug in the console.
- Portfolio queries go through a sparse GSI where gsi1pk/gsi1sk attributes are only set when an order item moves to COMPLETED. Accepted items never enter the index.
- Orders are persisted with BatchWriteItem rather than TransactWriteItems. Since validation runs before any write, there's no risk of partially persisting a bad order. Cheaper and faster.
- DynamoDB has no GROUP BY, so weighted average for portfolio is computed in Java on read. Fine for typical per-user data volumes.
- The low-level DynamoDbClient is used because the enhanced client doesn't handle single-table designs well when different entity types share the same table.