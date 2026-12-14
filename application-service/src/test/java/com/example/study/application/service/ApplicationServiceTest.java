package com.example.study.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.study.application.FailingSaveApplicationPort;
import com.example.study.application.InMemoryApplicationStore;
import com.example.study.application.RecordingPublishPort;
import com.example.study.application.domain.ApplicationSubmittedEvent;
import com.example.study.application.domain.StudyApplication;
import com.example.study.application.port.inbound.SubmitApplicationCommand;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ApplicationServiceTest {

    private final InMemoryApplicationStore store = new InMemoryApplicationStore();
    private final RecordingPublishPort publisher = new RecordingPublishPort();
    private final ApplicationService service = new ApplicationService(store, store, publisher);

    @Test
    @DisplayName("신청을 저장하고 UUID를 반환하며 그 UUID로 조회할 수 있다")
    void submitAndFind() {
        StudyApplication submitted = service.submit(new SubmitApplicationCommand("김하늘", "haneul@example.com"));

        StudyApplication found = service.getApplication(submitted.id()).orElseThrow();

        assertEquals(submitted.id(), found.id());
        assertEquals("김하늘", found.applicantName());
        assertEquals("haneul@example.com", found.email());
    }

    @Test
    @DisplayName("저장되지 않은 UUID로 조회하면 빈 결과를 반환한다")
    void findUnknown() {
        assertTrue(service.getApplication(UUID.randomUUID()).isEmpty());
    }

    @Test
    @DisplayName("정상 등록하면 신청 데이터를 담은 접수 이벤트 발행을 예약한다")
    void publishesEvent() {
        StudyApplication submitted = service.submit(new SubmitApplicationCommand("김하늘", "haneul@example.com"));

        assertEquals(1, publisher.events.size());
        ApplicationSubmittedEvent event = publisher.events.get(0);
        assertEquals(submitted.id(), event.applicationId());
        assertEquals("김하늘", event.applicantName());
        assertEquals("haneul@example.com", event.email());
    }

    @Test
    @DisplayName("저장에 실패하면 이벤트 발행을 호출하지 않는다")
    void saveFailureDoesNotPublish() {
        ApplicationService failingService = new ApplicationService(new FailingSaveApplicationPort(), store, publisher);

        assertThrows(IllegalStateException.class,
                () -> failingService.submit(new SubmitApplicationCommand("김하늘", "haneul@example.com")));

        assertTrue(publisher.events.isEmpty());
    }

    @Test
    @DisplayName("입력이 올바르지 않으면 저장도 발행도 하지 않는다")
    void invalidInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.submit(new SubmitApplicationCommand("김하늘", "not-an-email")));
        assertThrows(IllegalArgumentException.class,
                () -> service.submit(new SubmitApplicationCommand(" ", "haneul@example.com")));

        assertEquals(0, store.count());
        assertTrue(publisher.events.isEmpty());
    }
}
