package com.example.study.application

import com.example.study.application.adapter.outbound.persistence.StudyApplicationJpaRepository
import com.example.study.application.port.inbound.SubmitApplicationCommand
import com.example.study.application.port.inbound.SubmitApplicationUseCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import org.springframework.graphql.test.tester.GraphQlTester
import org.springframework.transaction.support.TransactionTemplate
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 실제 트랜잭션(H2)과 GraphQL 계층을 거쳐 등록·조회·커밋 후 발행을 확인한다. 브로커 대신 기록용 전송 포트를 쓴다. */
@SpringBootTest
@AutoConfigureGraphQlTester
class ApplicationFlowIntegrationTest {

    @TestConfiguration
    class RecordingSenderConfig {
        @Bean
        @Primary
        fun recordingSendPort() = RecordingSendPort()
    }

    @Autowired lateinit var graphQlTester: GraphQlTester
    @Autowired lateinit var sendPort: RecordingSendPort
    @Autowired lateinit var submitApplicationUseCase: SubmitApplicationUseCase
    @Autowired lateinit var repository: StudyApplicationJpaRepository
    @Autowired lateinit var transactionTemplate: TransactionTemplate

    @BeforeEach
    fun setUp() {
        sendPort.sent.clear()
        repository.deleteAll()
    }

    @Test
    fun `GraphQL로 등록한 신청을 UUID로 조회하고 커밋 후 이벤트가 전송된다`() {
        val id = graphQlTester.document(
            """
            mutation {
              submitApplication(input: { applicantName: "김하늘", email: "haneul@example.com" }) { id }
            }
            """.trimIndent(),
        ).execute()
            .path("submitApplication.id").entity(String::class.java).get()

        graphQlTester.document("query(${'$'}id: ID!) { application(id: ${'$'}id) { id applicantName email } }")
            .variable("id", id)
            .execute()
            .path("application.applicantName").entity(String::class.java).isEqualTo("김하늘")
            .path("application.email").entity(String::class.java).isEqualTo("haneul@example.com")

        assertEquals(1, sendPort.sent.size)
        assertEquals(id, sendPort.sent.single().applicationId.toString())
    }

    @Test
    fun `잘못된 이메일이면 GraphQL 오류를 돌려주고 이벤트를 보내지 않는다`() {
        graphQlTester.document(
            """
            mutation {
              submitApplication(input: { applicantName: "김하늘", email: "wrong" }) { id }
            }
            """.trimIndent(),
        ).execute()
            .errors().expect { it.errorType.toString() == "BAD_REQUEST" }

        assertTrue(sendPort.sent.isEmpty())
    }

    @Test
    fun `저장 트랜잭션이 롤백되면 신청도 남지 않고 이벤트도 보내지 않는다`() {
        transactionTemplate.executeWithoutResult { status ->
            submitApplicationUseCase.submit(SubmitApplicationCommand("김하늘", "haneul@example.com"))
            status.setRollbackOnly()
        }

        assertEquals(0, repository.count())
        assertTrue(sendPort.sent.isEmpty())
    }
}
