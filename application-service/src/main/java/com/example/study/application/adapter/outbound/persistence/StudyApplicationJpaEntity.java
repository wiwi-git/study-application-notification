package com.example.study.application.adapter.outbound.persistence;

import com.example.study.application.domain.StudyApplication;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "study_application")
public class StudyApplicationJpaEntity implements Persistable<UUID> {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "applicant_name", nullable = false)
    private String applicantName;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    /** 애플리케이션이 UUID를 부여하므로, merge 대신 persist가 되도록 새 엔티티임을 알린다. */
    @Transient
    private boolean isNewEntity = true;

    /** JPA가 조회 결과를 채울 때 쓰는 기본 생성자. */
    protected StudyApplicationJpaEntity() {
    }

    private StudyApplicationJpaEntity(UUID id, String applicantName, String email, Instant submittedAt) {
        this.id = id;
        this.applicantName = applicantName;
        this.email = email;
        this.submittedAt = submittedAt;
    }

    public static StudyApplicationJpaEntity from(StudyApplication application) {
        return new StudyApplicationJpaEntity(
                application.id(),
                application.applicantName(),
                application.email(),
                application.submittedAt()
        );
    }

    public StudyApplication toDomain() {
        return new StudyApplication(id, applicantName, email, submittedAt);
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return isNewEntity;
    }

    @PostPersist
    @PostLoad
    void markNotNew() {
        isNewEntity = false;
    }
}
