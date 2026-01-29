# Enterprise AI Assistant - Chat Service

Kotlin Spring Boot 기반 채팅/사용자 관리 서비스

## 기술 스택

- Kotlin 2.x
- Spring Boot 3.2+
- Spring WebFlux
- Spring Data JPA (PostgreSQL)
- Spring Data MongoDB (Cosmos DB)
- Java 21

## 주요 기능

- SSO 인증 (SAML/OIDC)
- 대화 관리 (CRUD)
- 메시지 관리
- 사용자 관리
- Agent 서비스 연동
- 내부 시스템 연동 (조직도/메일)

## 실행 방법

```bash
./gradlew bootRun
```

## 포트

- 8081

## 환경 변수

| 변수 | 설명 | 기본값 |
|------|------|--------|
| `DATABASE_URL` | PostgreSQL URL | - |
| `MONGODB_URI` | MongoDB/Cosmos DB URI | - |
| `REDIS_HOST` | Redis 호스트 | localhost |
| `AGENT_URL` | Agent 서비스 URL | http://localhost:8000 |
