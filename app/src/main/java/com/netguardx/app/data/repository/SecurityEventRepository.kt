package com.netguardx.app.data.repository

import androidx.lifecycle.asFlow
import com.netguardx.app.data.local.dao.SecurityEventDao
import com.netguardx.app.data.local.entity.SecurityEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface SecurityEventRepository {
    fun getAllEvents(): Flow<List<SecurityEvent>>
    fun getRecentEvents(limit: Int = 10): Flow<List<SecurityEvent>>
    fun getUnresolvedEvents(): Flow<List<SecurityEvent>>
    fun getUnresolvedCount(): Flow<Int>
    fun getTotalCount(): Flow<Int>
    fun getCountSince(timestamp: Long): Flow<Int>
    fun getCountBySeverity(severity: String): Flow<Int>
    suspend fun insertEvent(event: SecurityEvent): Long
    suspend fun markResolved(id: Long, resolved: Boolean)
    suspend fun deleteEvent(id: Long)
    suspend fun clearAll()
}

class SecurityEventRepositoryImpl(
    private val securityEventDao: SecurityEventDao
) : SecurityEventRepository {

    override fun getAllEvents(): Flow<List<SecurityEvent>> =
        securityEventDao.getAllEvents().asFlow()

    override fun getRecentEvents(limit: Int): Flow<List<SecurityEvent>> =
        securityEventDao.getRecentEvents(limit).asFlow()

    override fun getUnresolvedEvents(): Flow<List<SecurityEvent>> =
        securityEventDao.getUnresolvedEvents().asFlow()

    override fun getUnresolvedCount(): Flow<Int> =
        securityEventDao.getUnresolvedCount().asFlow()

    override fun getTotalCount(): Flow<Int> =
        securityEventDao.getTotalCount().asFlow()

    override fun getCountSince(timestamp: Long): Flow<Int> =
        securityEventDao.getCountSince(timestamp).asFlow()

    override fun getCountBySeverity(severity: String): Flow<Int> =
        securityEventDao.getCountBySeverity(severity).asFlow()

    override suspend fun insertEvent(event: SecurityEvent): Long =
        withContext(Dispatchers.IO) {
            securityEventDao.insert(event)
        }

    override suspend fun markResolved(id: Long, resolved: Boolean) =
        withContext(Dispatchers.IO) {
            securityEventDao.setResolved(id, resolved)
        }

    override suspend fun deleteEvent(id: Long) =
        withContext(Dispatchers.IO) {
            securityEventDao.deleteById(id)
        }

    override suspend fun clearAll() =
        withContext(Dispatchers.IO) {
            securityEventDao.clearAll()
        }
}
