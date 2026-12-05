package com.chacralens.app.domain.port

import com.chacralens.app.domain.model.FollowUp
import kotlinx.coroutines.flow.Flow

/** Port: stored treatment follow-ups. */
interface FollowUpRepository {
    fun observeAll(): Flow<List<FollowUp>>

    /** Inserts or replaces [followUp]. */
    suspend fun save(followUp: FollowUp)

    suspend fun get(id: String): FollowUp?

    suspend fun deleteAll()
}
