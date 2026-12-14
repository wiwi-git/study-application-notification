package com.example.study.application

import com.example.study.application.domain.ApplicationSubmittedEvent
import com.example.study.application.domain.StudyApplication
import com.example.study.application.port.outbound.LoadApplicationPort
import com.example.study.application.port.outbound.PublishApplicationEventPort
import com.example.study.application.port.outbound.SaveApplicationPort
import com.example.study.application.port.outbound.SendApplicationEventPort
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

class InMemoryApplicationStore : SaveApplicationPort, LoadApplicationPort {
    private val store = mutableMapOf<UUID, StudyApplication>()

    override fun save(application: StudyApplication): StudyApplication {
        store[application.id] = application
        return application
    }

    override fun load(id: UUID): StudyApplication? = store[id]

    fun count(): Int = store.size
}

class FailingSaveApplicationPort : SaveApplicationPort {
    override fun save(application: StudyApplication): StudyApplication =
        throw IllegalStateException("DB 저장 실패")
}

class RecordingPublishPort : PublishApplicationEventPort {
    val events = mutableListOf<ApplicationSubmittedEvent>()

    override fun publishAfterCommit(event: ApplicationSubmittedEvent) {
        events += event
    }
}

class RecordingSendPort(private val failure: Exception? = null) : SendApplicationEventPort {
    val sent = CopyOnWriteArrayList<ApplicationSubmittedEvent>()

    override fun send(event: ApplicationSubmittedEvent) {
        failure?.let { throw it }
        sent += event
    }
}
