package com.example.study.application.service

import com.example.study.application.FailingSaveApplicationPort
import com.example.study.application.InMemoryApplicationStore
import com.example.study.application.RecordingPublishPort
import com.example.study.application.port.inbound.SubmitApplicationCommand
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ApplicationServiceTest {

    private val store = InMemoryApplicationStore()
    private val publisher = RecordingPublishPort()
    private val service = ApplicationService(store, store, publisher)

    @Test
    fun `신청을 저장하고 UUID를 반환하며 그 UUID로 조회할 수 있다`() {
        val submitted = service.submit(SubmitApplicationCommand("김하늘", "haneul@example.com"))

        val found = service.getApplication(submitted.id)

        assertNotNull(found)
        assertEquals(submitted.id, found.id)
        assertEquals("김하늘", found.applicantName)
        assertEquals("haneul@example.com", found.email)
    }

    @Test
    fun `저장되지 않은 UUID로 조회하면 null을 반환한다`() {
        assertNull(service.getApplication(UUID.randomUUID()))
    }

    @Test
    fun `정상 등록하면 신청 데이터를 담은 접수 이벤트 발행을 예약한다`() {
        val submitted = service.submit(SubmitApplicationCommand("김하늘", "haneul@example.com"))

        assertEquals(1, publisher.events.size)
        val event = publisher.events.single()
        assertEquals(submitted.id, event.applicationId)
        assertEquals("김하늘", event.applicantName)
        assertEquals("haneul@example.com", event.email)
    }

    @Test
    fun `저장에 실패하면 이벤트 발행을 호출하지 않는다`() {
        val failingService = ApplicationService(FailingSaveApplicationPort(), store, publisher)

        assertThrows<IllegalStateException> {
            failingService.submit(SubmitApplicationCommand("김하늘", "haneul@example.com"))
        }

        assertTrue(publisher.events.isEmpty())
    }

    @Test
    fun `입력이 올바르지 않으면 저장도 발행도 하지 않는다`() {
        assertThrows<IllegalArgumentException> {
            service.submit(SubmitApplicationCommand("김하늘", "not-an-email"))
        }
        assertThrows<IllegalArgumentException> {
            service.submit(SubmitApplicationCommand(" ", "haneul@example.com"))
        }

        assertEquals(0, store.count())
        assertTrue(publisher.events.isEmpty())
    }
}
