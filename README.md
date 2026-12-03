# Scale to Prod

Real system design, built in code: from a single Java class to a production setup.

This repo holds the code for the [Scale to Prod YouTube channel](https://www.youtube.com/@scaletoprod). Each series builds one system step by step, and every episode has a git tag, so you can check out exactly the code from that video.

## Series

| Series | Folder | Status |
|---|---|---|
| Rate Limiter: Zero to Production | [`rate-limiter/`](rate-limiter/) | In progress, launches 12 Dec 2026 |
| Payment System Design | `payments/` | Next |

New episode every Saturday.

## Stack

Java 21, Spring Boot 3, Redis (from the distributed episodes), Docker Compose.

## How to follow along

```bash
git clone https://github.com/sunilkumarmys/scale-to-prod.git
cd scale-to-prod
git checkout rl-ep01        # the code exactly as it was at the end of Episode 1
cd rate-limiter
mvn test
```
