# 스터디 신청 접수와 비동기 알림

> **Kotlin 버전 안내**: 과제는 Kotlin 기반으로 제출해 통과했고, 이후 `main`을 Java 21로 변환했습니다.
> 제출·통과 당시의 Kotlin 코드는 [`kotlin-submission`](https://github.com/wiwi-git/study-application-notification/tree/kotlin-submission) 태그에 있습니다.
> (`git checkout kotlin-submission`)

스터디 신청을 저장하는 **application-service**와 접수 안내 메일을 보내는 **notification-service**가
RabbitMQ 이벤트(`study.application.submitted.v1`)만으로 협력하는 예제입니다.

- Java 21 · Spring Boot 3.5 · Gradle(Kotlin DSL 빌드 스크립트) 멀티 모듈
- 신청 서비스: GraphQL(Spring for GraphQL) · H2(JPA) · RabbitMQ 발행
- 알림 서비스: RabbitMQ 구독 · 메일 발송 시뮬레이션(로그)

```
study-apply
├── application-service   # 독립 실행: ApplicationServiceApplication
└── notification-service  # 독립 실행: NotificationServiceApplication
```

전체 구성도, 시퀀스 다이어그램, 파일별 코드 지도는 [ARCHITECTURE.md](ARCHITECTURE.md)에 있습니다.

## 실행 방법

필요한 것: JDK 21 이상, Docker(RabbitMQ용).

```bash
# 1. RabbitMQ 실행 (관리 화면: http://localhost:15672, guest/guest)
docker compose up -d

# 2. 알림 서비스 실행 (큐·바인딩을 선언하므로 먼저 띄우는 것을 권장)
./gradlew :notification-service:bootRun

# 3. 다른 터미널에서 신청 서비스 실행 (http://localhost:8080)
./gradlew :application-service:bootRun

# 테스트 (브로커 없이 실행됨)
./gradlew test
```

RabbitMQ 접속 정보는 `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USERNAME`, `RABBITMQ_PASSWORD` 환경 변수로 바꿀 수 있습니다.

### GraphQL 사용 예

GraphiQL: http://localhost:8080/graphiql

```graphql
mutation {
  submitApplication(input: { applicantName: "김하늘", email: "haneul@example.com" }) {
    id
    applicantName
    email
    submittedAt
  }
}

query {
  application(id: "<위에서 받은 id>") { id applicantName email submittedAt }
}
```

```bash
curl -s localhost:8080/graphql -H 'Content-Type: application/json' \
  -d '{"query":"mutation { submitApplication(input:{applicantName:\"김하늘\", email:\"haneul@example.com\"}) { id } }"}'
```

등록하면 알림 서비스 로그에 다음과 같은 줄이 남습니다.

```
접수 안내 메일 발송 성공 eventId=... applicationId=... email=haneul@example.com messageId=sim-...
```

## 구조 (헥사고날 아키텍처)

유스케이스(서비스)는 포트 인터페이스에만 의존하고, GraphQL·JPA·RabbitMQ는 어댑터로 분리했습니다.

```
application-service/src/main/java/com/example/study/application
├── domain/                     StudyApplication, ApplicationSubmittedEvent
├── port/inbound/               SubmitApplicationUseCase, GetApplicationQuery
├── port/outbound/              SaveApplicationPort, LoadApplicationPort,
│                               PublishApplicationEventPort, SendApplicationEventPort
├── service/                    ApplicationService (@Transactional)
└── adapter/
    ├── inbound/graphql/        ApplicationGraphQLController (Mutation/Query)
    ├── outbound/persistence/   ApplicationPersistenceAdapter (JPA + H2)
    └── outbound/messaging/     AfterCommitApplicationEventPublisher, RabbitApplicationEventSender

notification-service/src/main/java/com/example/study/notification
├── domain/                     Mail, MailSendResult, NotificationResult
├── port/inbound/               SendApplicationReceivedMailUseCase
├── port/outbound/              MailSenderPort
├── service/                    NotificationService (발송 결과 로그)
└── adapter/
    ├── inbound/messaging/      ApplicationSubmittedListener (@RabbitListener)
    └── outbound/mail/          LoggingMailSenderAdapter (발송 시뮬레이션)
```

### 커밋 이후에만 발행

`ApplicationService.submit`은 하나의 트랜잭션에서 신청을 저장한 뒤 `PublishApplicationEventPort.publishAfterCommit`을 호출합니다.
구현체 `AfterCommitApplicationEventPublisher`는 그 자리에서 보내지 않고 `TransactionSynchronization.afterCommit` 콜백을 등록합니다.

- 저장이 예외로 실패하면 발행 예약 코드까지 가지 않습니다.
- 롤백되면 `afterCommit`이 불리지 않으므로 이벤트가 나가지 않습니다.
- 트랜잭션 밖에서 호출되면 커밋을 보장할 수 없으므로 발행하지 않고 예외를 던집니다.

### 이벤트 계약

- Exchange: `study.application.events` (topic), Routing key: `study.application.submitted.v1`
- Queue(알림 서비스): `notification.study-application-submitted`, 처리 실패 시 `...dlq`로 이동
- AMQP `message_id` = `metadata.eventId`, `content_type` = `application/json`

```json
{
  "metadata": {
    "eventId": "b1a0f830-2e0d-4a97-a45d-77bf58bcf0ce",
    "eventType": "study.application.submitted",
    "version": 1,
    "occurredAt": "2026-12-14T00:00:00Z"
  },
  "payload": {
    "applicationId": "918398b1-56fc-4c9a-a589-a594ef26d0fd",
    "applicantName": "김하늘",
    "email": "haneul@example.com"
  }
}
```

`metadata`는 이벤트 식별·버전 정보, `payload`는 신청 데이터만 담습니다. 알림 서비스는 신청 서비스의 클래스를 공유하지 않고 자기가 읽을 필드만 정의하며(모르는 필드는 무시), 지원하지 않는 `version`은 재전달하지 않고 DLQ로 보냅니다. 알림에 필요한 신청 ID와 이메일은 모두 이벤트에서 읽고, 신청 서비스에 다시 조회하지 않습니다.

## 테스트

| 테스트 | 검증 내용 |
| --- | --- |
| `ApplicationServiceTest` | 신청 등록·UUID 조회, 정상 등록 시 이벤트 발행 예약, **저장 실패 시 발행 미호출**, 잘못된 입력 거절 |
| `AfterCommitApplicationEventPublisherTest` | 커밋 전에는 미전송·커밋 후 1회 전송, **롤백 시 미전송**, 트랜잭션 밖 호출 거절 |
| `ApplicationSubmittedMessageTest` | 라우팅 키, metadata/payload로 나뉜 JSON 구조 |
| `ApplicationFlowIntegrationTest` | H2 + GraphQL로 등록→조회, 실제 트랜잭션 롤백 시 저장·전송 모두 없음 |
| `ApplicationSubmittedListenerTest` | **수신한 JSON만으로** 신청 ID·이메일을 읽어 알림 유스케이스 호출, 미지원 버전 거절 |
| `NotificationServiceTest` | 이벤트의 이메일로 메일 발송, 성공·실패 결과 로그 |

## 장애 복구 설계: DB 커밋 후 발행 전에 멈춘다면

### 문제

현재 구현은 "커밋 후 발행"이라 롤백된 신청의 이벤트가 나가는 일은 없지만, 반대 방향의 틈이 남습니다.

```
[신청 INSERT] → [COMMIT] ──✗── [RabbitMQ 발행]
                         ↑ 여기서 브로커가 죽거나 신청 서비스 프로세스가 종료되면
```

신청은 DB에 남았는데 이벤트는 메모리(afterCommit 콜백)에만 있었으므로 재시작하면 사라집니다. 신청자는 접수 메일을 영영 받지 못하고, 아무도 이 사실을 모릅니다. DB와 브로커는 하나의 트랜잭션으로 묶을 수 없으니(2PC를 쓰지 않는 한), **"보내야 할 이벤트"를 DB 트랜잭션 안에 같이 기록**해 두는 방식(Transactional Outbox)으로 복구합니다.

### 1. 어떤 데이터를 언제 저장하나

신청을 INSERT하는 **같은 트랜잭션**에서 `outbox_event` 행도 INSERT합니다. 커밋되면 신청과 이벤트가 함께 남고, 롤백되면 둘 다 없습니다. "신청은 있는데 이벤트 기록이 없는" 상태가 생기지 않습니다.

| 컬럼 | 설명 |
| --- | --- |
| `event_id` (PK) | `metadata.eventId`. 재전송해도 바뀌지 않는 이벤트 식별자 |
| `aggregate_id` | 신청 ID |
| `routing_key` | `study.application.submitted.v1` |
| `payload` | 발행할 JSON 전문(metadata + payload). 재전송 시 다시 만들지 않고 그대로 보낸다 |
| `status` | `PENDING` → `PUBLISHED` (재시도 한도 초과 시 `FAILED`) |
| `attempts`, `next_attempt_at`, `last_error` | 재시도 횟수와 백오프, 마지막 실패 사유 |
| `created_at`, `published_at` | 생성 시각, 발행 완료 시각 |

이 설계에서는 `PublishApplicationEventPort` 구현만 "afterCommit 콜백 등록"에서 "outbox 저장"으로 바뀌고, 유스케이스 코드는 그대로입니다.

### 2. 누가 재전송하나

신청 서비스 안의 **Outbox Relay**(스케줄러)가 맡습니다.

- 서비스가 시작될 때와 그 뒤 주기적으로(예: 1초) `status = PENDING AND next_attempt_at <= now()`인 행을 `created_at` 순으로 가져와 발행합니다. 그래서 커밋 직후 프로세스가 죽어도, **재시작한 서비스가 outbox 테이블에서 미발행 이벤트를 찾아 자동으로 보냅니다.** 브로커가 죽어 있던 경우에도 브로커가 돌아오면 다음 폴링에서 나갑니다.
- 지연을 줄이려면 지금처럼 커밋 직후 바로 한 번 보내고, 그 결과도 outbox에 기록합니다. 즉시 발행이 실패하거나 프로세스가 죽어도 Relay가 다시 처리하므로 유실되지 않습니다.
- 인스턴스가 여러 개면 `SELECT ... FOR UPDATE SKIP LOCKED`(MariaDB 10.6+)로 행을 나눠 가져가 같은 행을 동시에 보내지 않게 합니다.
- 실패하면 `attempts`를 올리고 지수 백오프로 `next_attempt_at`을 미룹니다. 한도를 넘으면 `FAILED`로 두고 알림·수동 재처리 대상으로 삼습니다.

### 3. 무엇을 기준으로 발행 완료를 기록하나

`rabbitTemplate.send()`가 예외 없이 반환됐다는 것만으로는 브로커가 메시지를 받았다는 보장이 없습니다. 그래서

- **Publisher Confirms**(`spring.rabbitmq.publisher-confirm-type: correlated`)를 켜고, 해당 `event_id`에 대한 브로커의 **ack를 받은 뒤에만** `status = PUBLISHED`, `published_at = now()`로 바꿉니다.
- `publisher-returns` + `mandatory`를 켜서 라우팅할 큐가 없어 반환된 메시지는 ack가 와도 완료로 치지 않습니다.
- nack나 confirm 타임아웃이면 `PENDING`을 유지해 다음 폴링에서 다시 보냅니다.
- 메시지는 persistent, 큐는 durable로 둬서 브로커가 재시작해도 ack된 메시지가 남게 합니다.
- `PUBLISHED` 행은 보관 기간(예: 7일)이 지나면 배치로 지웁니다.

### 4. 재전송으로 생기는 중복은 어떻게 다루나

브로커는 메시지를 받았지만 ack가 신청 서비스에 도착하기 전에 서비스가 종료되면, outbox 행은 아직 `PENDING`이라 재시작 후 **같은 이벤트를 한 번 더 보냅니다.** Outbox는 "최소 한 번(at-least-once)" 전달을 보장할 뿐 "정확히 한 번"은 아닙니다. 그래서 중복은 소비자가 막습니다.

- 재전송해도 `event_id`(= AMQP `message_id`)는 그대로입니다.
- 알림 서비스는 `processed_event(event_id PK, processed_at)` 테이블을 두고, 처리 전에 `event_id`를 INSERT합니다. 키 중복이면 이미 처리한 이벤트이므로 로그만 남기고 ack합니다(멱등 소비자).
- 메일처럼 되돌릴 수 없는 부수 효과는 "기록 먼저냐, 발송 먼저냐"를 정해야 합니다. 기록 → 발송 순서면 발송 실패 시 메일이 누락될 수 있고, 발송 → 기록 순서면 기록 전에 죽었을 때 메일이 두 번 갈 수 있습니다. 접수 안내 메일은 두 번 가는 쪽이 덜 해로우므로 **발송 후 기록**을 택하고, 실제 메일 서비스를 쓴다면 `event_id`를 멱등 키로 넘겨 그쪽에서도 중복을 걸러냅니다.

### 장애 시나리오 요약

| 시점 | 결과 |
| --- | --- |
| 신청 저장 중 실패 / 롤백 | 신청·outbox 둘 다 없음 → 이벤트 없음 |
| 커밋 직후, 발행 전 서비스 종료 | outbox `PENDING` 남음 → 재시작한 Relay가 발행 |
| 커밋 후 브로커 다운 | 발행 실패, `PENDING` 유지 → 브로커 복구 후 Relay가 발행 |
| 브로커 수신 후, ack 받기 전 서비스 종료 | 재시작 후 같은 `event_id`로 재발행 → 알림 서비스가 중복으로 판단해 건너뜀 |
| 알림 처리 중 예외 | 리스너 재시도(3회) 후 DLQ로 이동, 원인 수정 후 재처리 |
| 지원하지 않는 이벤트 버전 | 재시도 없이 곧바로 DLQ로 이동 |

> 구현 범위: 커밋 후 발행, 이벤트 계약, DLQ와 리스너 재시도까지 코드로 구현했고, Outbox 테이블·Relay·Publisher Confirms 기반 완료 기록과 멱등 소비자는 위 설계 문서로 제출합니다.
