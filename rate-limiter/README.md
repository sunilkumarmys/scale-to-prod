# Rate Limiter: Zero to Production

A rate limiter built step by step in Java 21 + Spring Boot 3: from one in-memory class to a distributed, monitored production setup with Redis.

## Episodes

| Ep | Topic | Git tag | Video |
|---|---|---|---|
| 0 | What we'll build, from zero to production | `rl-ep00` | coming 12 Dec |
| 1 | Fixed window rate limiter in Java + Spring Boot | `rl-ep01` | coming 19 Dec |
| 2 | Sliding window (log vs counter) | `rl-ep02` | coming 26 Dec |
| 3 | Leaky bucket vs token bucket | `rl-ep03` | coming 2 Jan |
| 4 | Distributed rate limiter with Redis + Lua | `rl-ep04` | coming 9 Jan |
| 5 | Production: config, fail-open, monitoring, load tests | `rl-ep05` | coming 16 Jan |
| 6 | Rate limiter system design interview walkthrough | `rl-ep06` | coming 23 Jan |

## Run it

Needs Java 21 and Maven.

```bash
mvn spring-boot:run
```

Then hit the API more than 5 times in a minute:

```bash
for i in $(seq 1 7); do
  curl -s -o /dev/null -w "%{http_code}  remaining=%header{x-ratelimit-remaining}\n" http://localhost:8080/api/orders
done
```

The first 5 return `200`, then you get `429 Too Many Requests` with a `Retry-After` header.

Change the limit in `src/main/resources/application.yml`:

```yaml
ratelimiter:
  limit: 5
  window: 1m
```

## How it's organised

```
src/main/java/dev/scaletoprod/ratelimiter/
├── RateLimiter.java            # the one interface every algorithm implements
├── RateLimitResult.java        # allowed? remaining? when does it reset?
├── algorithms/
│   └── FixedWindowRateLimiter.java   # Episode 1
├── config/                     # properties + wiring
└── web/
    ├── RateLimitFilter.java    # applies the limiter to /api/**, sets headers, returns 429
    └── OrderController.java    # a demo API to protect
```

## Episode 1: the known flaw

The fixed window has a boundary burst: a client can send the full limit at the end of one window and the full limit again at the start of the next. That lets 2x the limit through in about a second. `FixedWindowRateLimiterTest.boundaryBurstLetsTwiceTheLimitThrough` proves it, and Episode 2 fixes it.
