package com.example.study.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.study.application.adapter.outbound.persistence.StudyApplicationJpaRepository;
import com.example.study.application.port.inbound.SubmitApplicationCommand;
import com.example.study.application.port.inbound.SubmitApplicationUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.transaction.support.TransactionTemplate;

/** 실제 트랜잭션(H2)과 GraphQL 계층을 거쳐 등록·조회·커밋 후 발행을 확인한다. 브로커 대신 기록용 전송 포트를 쓴다. */
@SpringBootTest
@AutoConfigureGraphQlTester
class ApplicationFlowIntegrationTest {

    @TestConfiguration
    static class RecordingSenderConfig {
        @Bean
        @Primary
        RecordingSendPort recordingSendPort() {
            return new RecordingSendPort();
        }
    }

    @Autowired GraphQlTester graphQlTester;
    @Autowired RecordingSendPort sendPort;
    @Autowired SubmitApplicationUseCase submitApplicationUseCase;
    @Autowired StudyApplicationJpaRepository repository;
    @Autowired TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        sendPort.sent.clear();
        repository.deleteAll();
    }

    @Test
    @DisplayName("GraphQL로 등록한 신청을 UUID로 조회하고 커밋 후 이벤트가 전송된다")
    void submitQueryAndPublish() {
        String id = graphQlTester.document("""
                mutation {
                  submitApplication(input: { applicantName: "김하늘", email: "haneul@example.com" }) { id }
                }
                """)
                .execute()
                .path("submitApplication.id").entity(String.class).get();

        graphQlTester.document("query($id: ID!) { application(id: $id) { id applicantName email } }")
                .variable("id", id)
                .execute()
                .path("application.applicantName").entity(String.class).isEqualTo("김하늘")
                .path("application.email").entity(String.class).isEqualTo("haneul@example.com");

        assertEquals(1, sendPort.sent.size());
        assertEquals(id, sendPort.sent.get(0).applicationId().toString());
    }

    @Test
    @DisplayName("잘못된 이메일이면 GraphQL 오류를 돌려주고 이벤트를 보내지 않는다")
    void invalidEmail() {
        graphQlTester.document("""
                mutation {
                  submitApplication(input: { applicantName: "김하늘", email: "wrong" }) { id }
                }
                """)
                .execute()
                .errors().expect(error -> "BAD_REQUEST".equals(String.valueOf(error.getErrorType())));

        assertTrue(sendPort.sent.isEmpty());
    }

    @Test
    @DisplayName("저장 트랜잭션이 롤백되면 신청도 남지 않고 이벤트도 보내지 않는다")
    void rollback() {
        transactionTemplate.executeWithoutResult(status -> {
            submitApplicationUseCase.submit(new SubmitApplicationCommand("김하늘", "haneul@example.com"));
            status.setRollbackOnly();
        });

        assertEquals(0, repository.count());
        assertTrue(sendPort.sent.isEmpty());
    }
}
