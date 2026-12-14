# 구성도와 코드 지도

## 1. 시스템 구성도

두 서비스는 서로 직접 호출하지 않고, RabbitMQ 이벤트로만 협력합니다.

```mermaid
flowchart LR
    client["클라이언트<br/>(GraphiQL / curl)"]

    subgraph AS["application-service :8080"]
        gql["GraphQL<br/>/graphql"]
        appCore["신청 유스케이스"]
        h2[("H2<br/>study_application")]
    end

    subgraph MQ["RabbitMQ"]
        ex{{"exchange<br/>study.application.events<br/>(topic)"}}
        q[["queue<br/>notification.study-application-submitted"]]
        dlx{{"exchange<br/>study.application.events.dlx"}}
        dlq[["queue<br/>...submitted.dlq"]]
    end

    subgraph NS["notification-service"]
        listener["@RabbitListener"]
        notiCore["알림 유스케이스"]
        mail["메일 발송 시뮬레이션<br/>(로그)"]
    end

    client -- "submitApplication / application" --> gql
    gql --> appCore
    appCore -- "저장·조회 (JPA)" --> h2
    appCore -- "커밋 후 발행<br/>study.application.submitted.v1" --> ex
    ex -- "routing key 일치" --> q
    q --> listener
    listener --> notiCore
    notiCore --> mail
    q -. "3회 재시도 실패 / 미지원 버전" .-> dlx
    dlx -.-> dlq
```

## 2. 서비스별 헥사고날 구조

유스케이스(서비스)는 포트 인터페이스에만 의존하고, 프레임워크·인프라는 어댑터가 담당합니다.

### application-service

```mermaid
flowchart LR
    subgraph IN["인바운드 어댑터"]
        ctrl["ApplicationGraphQLController"]
        err["GraphQLExceptionResolver"]
    end

    subgraph CORE["애플리케이션 코어"]
        subgraph PIN["port.inbound"]
            uc1(["SubmitApplicationUseCase"])
            uc2(["GetApplicationQuery"])
        end
        svc["ApplicationService<br/>@Transactional"]
        subgraph DOM["domain"]
            ent["StudyApplication"]
            evt["ApplicationSubmittedEvent"]
        end
        subgraph POUT["port.outbound"]
            p1(["SaveApplicationPort"])
            p2(["LoadApplicationPort"])
            p3(["PublishApplicationEventPort"])
            p4(["SendApplicationEventPort"])
        end
    end

    subgraph OUT["아웃바운드 어댑터"]
        jpa["ApplicationPersistenceAdapter<br/>+ StudyApplicationJpaEntity"]
        after["AfterCommitApplicationEventPublisher"]
        rabbit["RabbitApplicationEventSender<br/>+ ApplicationSubmittedMessage"]
    end

    ctrl --> uc1 & uc2
    uc1 & uc2 -. 구현 .- svc
    svc --> ent & evt
    svc --> p1 & p2 & p3
    p1 & p2 -. 구현 .- jpa
    p3 -. 구현 .- after
    after --> p4
    p4 -. 구현 .- rabbit
```

### notification-service

```mermaid
flowchart LR
    subgraph IN["인바운드 어댑터"]
        lis["ApplicationSubmittedListener<br/>+ ApplicationSubmittedMessage"]
    end

    subgraph CORE["애플리케이션 코어"]
        uc(["SendApplicationReceivedMailUseCase"])
        svc["NotificationService<br/>(결과 로그)"]
        dom["Mail / MailSendResult / NotificationResult"]
        port(["MailSenderPort"])
    end

    subgraph OUT["아웃바운드 어댑터"]
        mail["LoggingMailSenderAdapter"]
    end

    lis --> uc
    uc -. 구현 .- svc
    svc --> dom
    svc --> port
    port -. 구현 .- mail
```

## 3. 신청 접수 흐름 (시퀀스)

```mermaid
sequenceDiagram
    autonumber
    actor C as 클라이언트
    participant G as GraphQLController
    participant S as ApplicationService
    participant DB as JPA / H2
    participant A as AfterCommitPublisher
    participant R as RabbitEventSender
    participant MQ as RabbitMQ
    participant L as Listener
    participant N as NotificationService
    participant M as LoggingMailSender

    C->>G: mutation submitApplication(name, email)
    G->>S: submit(command)
    Note over S: 트랜잭션 시작
    S->>DB: save(StudyApplication)
    S->>A: publishAfterCommit(event)
    A-->>A: afterCommit 콜백 등록만 함
    Note over S: COMMIT
    A->>R: (afterCommit) send(event)
    R->>MQ: study.application.submitted.v1 (JSON)
    S-->>G: StudyApplication
    G-->>C: { id(UUID), ... }

    MQ->>L: 메시지 전달
    L->>L: version == 1 확인
    L->>N: send(eventId, applicationId, name, email)
    N->>M: send(Mail)
    M-->>N: Sent(messageId)
    N->>N: "접수 안내 메일 발송 성공" 로그
```

저장 실패나 롤백이면 `afterCommit`이 불리지 않으므로 6번 이후의 발행 단계(`R` → `MQ`)로 가지 않습니다.

## 4. 코드 지도

### 루트

| 파일 | 역할 |
| --- | --- |
| [settings.gradle.kts](settings.gradle.kts) | 두 모듈 포함 |
| [build.gradle.kts](build.gradle.kts) | Kotlin 2.2.21 · Spring Boot 3.5.7 플러그인, Java 21 타깃 공통 설정 |
| [docker-compose.yml](docker-compose.yml) | 로컬 RabbitMQ (5672, 관리 화면 15672) |
| [README.md](README.md) | 실행 방법, 이벤트 계약, 장애 복구 설계 |

### application-service

경로 접두사: `application-service/src/main/kotlin/com/example/study/application/`

| 계층 | 파일 | 역할 |
| --- | --- | --- |
| 진입점 | [ApplicationServiceApplication.kt](application-service/src/main/kotlin/com/example/study/application/ApplicationServiceApplication.kt) | Spring Boot `main` |
| domain | [StudyApplication.kt](application-service/src/main/kotlin/com/example/study/application/domain/StudyApplication.kt) | 신청 모델, 이름·이메일 검증, UUID 부여 |
| domain | [ApplicationSubmittedEvent.kt](application-service/src/main/kotlin/com/example/study/application/domain/ApplicationSubmittedEvent.kt) | 접수 도메인 이벤트(eventId, 신청 데이터) |
| port.inbound | [ApplicationUseCases.kt](application-service/src/main/kotlin/com/example/study/application/port/inbound/ApplicationUseCases.kt) | `SubmitApplicationUseCase`, `GetApplicationQuery`, 커맨드 |
| port.outbound | [ApplicationPorts.kt](application-service/src/main/kotlin/com/example/study/application/port/outbound/ApplicationPorts.kt) | 저장·조회·커밋 후 발행·브로커 전송 포트 |
| service | [ApplicationService.kt](application-service/src/main/kotlin/com/example/study/application/service/ApplicationService.kt) | `@Transactional` 저장 → 발행 예약, 조회 |
| adapter.inbound | [ApplicationGraphQLController.kt](application-service/src/main/kotlin/com/example/study/application/adapter/inbound/graphql/ApplicationGraphQLController.kt) | `submitApplication` Mutation, `application` Query |
| adapter.inbound | [GraphQLExceptionResolver.kt](application-service/src/main/kotlin/com/example/study/application/adapter/inbound/graphql/GraphQLExceptionResolver.kt) | 검증 오류 → `BAD_REQUEST` |
| adapter.outbound | [ApplicationPersistenceAdapter.kt](application-service/src/main/kotlin/com/example/study/application/adapter/outbound/persistence/ApplicationPersistenceAdapter.kt) | JPA 엔티티·리포지토리·저장/조회 어댑터 |
| adapter.outbound | [AfterCommitApplicationEventPublisher.kt](application-service/src/main/kotlin/com/example/study/application/adapter/outbound/messaging/AfterCommitApplicationEventPublisher.kt) | **커밋 후에만 전송**(TransactionSynchronization) |
| adapter.outbound | [RabbitApplicationEventSender.kt](application-service/src/main/kotlin/com/example/study/application/adapter/outbound/messaging/RabbitApplicationEventSender.kt) | JSON 직렬화, messageId=eventId, RabbitMQ 발행 |
| adapter.outbound | [ApplicationSubmittedMessage.kt](application-service/src/main/kotlin/com/example/study/application/adapter/outbound/messaging/ApplicationSubmittedMessage.kt) | 이벤트 JSON 계약(metadata/payload), 라우팅 키 |
| config | [RabbitConfig.kt](application-service/src/main/kotlin/com/example/study/application/config/RabbitConfig.kt) | 토픽 익스체인지 선언 |
| resources | [schema.graphqls](application-service/src/main/resources/graphql/schema.graphqls) | GraphQL 스키마 |
| resources | [application.yml](application-service/src/main/resources/application.yml) | H2, GraphiQL, RabbitMQ 접속, 익스체인지 이름 |

### notification-service

경로 접두사: `notification-service/src/main/kotlin/com/example/study/notification/`

| 계층 | 파일 | 역할 |
| --- | --- | --- |
| 진입점 | [NotificationServiceApplication.kt](notification-service/src/main/kotlin/com/example/study/notification/NotificationServiceApplication.kt) | Spring Boot `main` |
| domain | [Mail.kt](notification-service/src/main/kotlin/com/example/study/notification/domain/Mail.kt) | `Mail`, `MailSendResult`(Sent/Failed), `NotificationResult` |
| port.inbound | [SendApplicationReceivedMailUseCase.kt](notification-service/src/main/kotlin/com/example/study/notification/port/inbound/SendApplicationReceivedMailUseCase.kt) | 접수 안내 메일 유스케이스, 커맨드 |
| port.outbound | [MailSenderPort.kt](notification-service/src/main/kotlin/com/example/study/notification/port/outbound/MailSenderPort.kt) | 메일 발송 포트 |
| service | [NotificationService.kt](notification-service/src/main/kotlin/com/example/study/notification/service/NotificationService.kt) | 메일 작성·발송, 성공/실패 로그 |
| adapter.inbound | [ApplicationSubmittedListener.kt](notification-service/src/main/kotlin/com/example/study/notification/adapter/inbound/messaging/ApplicationSubmittedListener.kt) | `@RabbitListener`, 버전 확인, 커맨드 변환 |
| adapter.inbound | [ApplicationSubmittedMessage.kt](notification-service/src/main/kotlin/com/example/study/notification/adapter/inbound/messaging/ApplicationSubmittedMessage.kt) | 소비자 쪽 이벤트 JSON 계약(필요한 필드만) |
| adapter.outbound | [LoggingMailSenderAdapter.kt](notification-service/src/main/kotlin/com/example/study/notification/adapter/outbound/mail/LoggingMailSenderAdapter.kt) | 로그로 메일 발송 시뮬레이션 |
| config | [RabbitConfig.kt](notification-service/src/main/kotlin/com/example/study/notification/config/RabbitConfig.kt) | 익스체인지·큐·바인딩·DLX/DLQ, JSON 컨버터 |
| resources | [application.yml](notification-service/src/main/resources/application.yml) | RabbitMQ 접속, 리스너 재시도, 큐 이름 |

### 테스트 지도

| 테스트 | 대상 | 검증 |
| --- | --- | --- |
| [ApplicationServiceTest.kt](application-service/src/test/kotlin/com/example/study/application/service/ApplicationServiceTest.kt) | ApplicationService | 등록·조회, 발행 예약, 저장 실패 시 미발행, 입력 검증 |
| [AfterCommitApplicationEventPublisherTest.kt](application-service/src/test/kotlin/com/example/study/application/adapter/outbound/messaging/AfterCommitApplicationEventPublisherTest.kt) | 커밋 후 발행 어댑터 | 커밋 후 1회 전송, 롤백 시 미전송, 트랜잭션 밖 거절 |
| [ApplicationSubmittedMessageTest.kt](application-service/src/test/kotlin/com/example/study/application/adapter/outbound/messaging/ApplicationSubmittedMessageTest.kt) | 이벤트 JSON | 라우팅 키, metadata/payload 구조 |
| [ApplicationFlowIntegrationTest.kt](application-service/src/test/kotlin/com/example/study/application/ApplicationFlowIntegrationTest.kt) | GraphQL + H2 전체 | 등록→조회, 오류 응답, 실제 롤백 시 저장·전송 없음 |
| [Fakes.kt](application-service/src/test/kotlin/com/example/study/application/Fakes.kt) | 테스트 도우미 | 메모리 저장소, 실패 저장소, 기록용 발행/전송 포트 |
| [ApplicationSubmittedListenerTest.kt](notification-service/src/test/kotlin/com/example/study/notification/adapter/inbound/messaging/ApplicationSubmittedListenerTest.kt) | 리스너 | 이벤트 JSON만으로 처리, 미지원 버전 거절 |
| [NotificationServiceTest.kt](notification-service/src/test/kotlin/com/example/study/notification/service/NotificationServiceTest.kt) | NotificationService | 메일 수신자·본문, 성공/실패 로그 |

## 5. 체크리스트 ↔ 코드

| 과제 요구사항 | 어디에 있나 |
| --- | --- |
| 두 모듈 독립 실행 진입점 | `ApplicationServiceApplication.kt`, `NotificationServiceApplication.kt` |
| 유스케이스와 어댑터·포트 분리 | 각 모듈의 `port/`, `service/`, `adapter/` 패키지 |
| GraphQL Mutation/Query, UUID 반환 | `ApplicationGraphQLController.kt`, `schema.graphqls` |
| 커밋 후에만 RabbitMQ 발행 | `AfterCommitApplicationEventPublisher.kt` |
| 라우팅 키 + 버전/신청 데이터 분리 JSON | `ApplicationSubmittedMessage.kt`(양쪽 모듈) |
| 이벤트 수신 → ID·이메일 읽고 결과 로그 | `ApplicationSubmittedListener.kt`, `NotificationService.kt` |
| 단위 테스트 | 위 테스트 지도 |
| 장애 복구 설계 | [README.md](README.md) "장애 복구 설계" 절 |
