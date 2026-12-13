# Rate limiting

Expensive endpoints (AI calls) are limited per user with `KeyedRateLimiter` (`service.util`, based on Bucket4j +
Caffeine). Limits are in memory per backend instance and reset on restart.

## Usage

```java
private final KeyedRateLimiter<UUID> chatRateLimiter = new KeyedRateLimiter<>(40, Duration.ofMinutes(5));

private void assertWithinRateLimit(UserEntity subject) {
    if (!chatRateLimiter.tryConsume(subject.getId()))
        throw new RateLimitExceededException();
}
```

- One limiter per feature, held as a field in the **controller**. Key: the current user's ID.
- `capacity` requests per `duration`, refilled continuously (greedy). Idle keys are evicted after `duration`.
- Check the limit **before** calling the service.
- `RateLimitExceededException` is mapped by `GlobalExceptionHandler` to `429 Too Many Requests` (`ProblemDetail`).

## Current limits

| Endpoint                                | Limit                       |
| --------------------------------------- | --------------------------- |
| `POST /api/chat/`, `/api/chat/{chatId}` | 40 / 5 min, shared per user |
