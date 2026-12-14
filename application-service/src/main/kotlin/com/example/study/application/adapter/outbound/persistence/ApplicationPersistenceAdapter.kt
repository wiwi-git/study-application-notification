package com.example.study.application.adapter.outbound.persistence

import com.example.study.application.domain.StudyApplication
import com.example.study.application.port.outbound.LoadApplicationPort
import com.example.study.application.port.outbound.SaveApplicationPort
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.domain.Persistable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "study_application")
class StudyApplicationJpaEntity(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private val id: UUID,

    @Column(name = "applicant_name", nullable = false)
    val applicantName: String,

    @Column(name = "email", nullable = false)
    val email: String,

    @Column(name = "submitted_at", nullable = false)
    val submittedAt: Instant,
) : Persistable<UUID> {

    /** 애플리케이션이 UUID를 부여하므로, merge 대신 persist가 되도록 새 엔티티임을 알린다. */
    @jakarta.persistence.Transient
    private var isNewEntity: Boolean = true

    override fun getId(): UUID = id

    override fun isNew(): Boolean = isNewEntity

    @jakarta.persistence.PostPersist
    @jakarta.persistence.PostLoad
    fun markNotNew() {
        isNewEntity = false
    }

    fun toDomain() = StudyApplication(
        id = id,
        applicantName = applicantName,
        email = email,
        submittedAt = submittedAt,
    )

    companion object {
        fun from(application: StudyApplication) = StudyApplicationJpaEntity(
            id = application.id,
            applicantName = application.applicantName,
            email = application.email,
            submittedAt = application.submittedAt,
        )
    }
}

interface StudyApplicationJpaRepository : JpaRepository<StudyApplicationJpaEntity, UUID>

@Component
class ApplicationPersistenceAdapter(
    private val repository: StudyApplicationJpaRepository,
) : SaveApplicationPort, LoadApplicationPort {

    override fun save(application: StudyApplication): StudyApplication =
        repository.save(StudyApplicationJpaEntity.from(application)).toDomain()

    override fun load(id: UUID): StudyApplication? =
        repository.findById(id).map { it.toDomain() }.orElse(null)
}
