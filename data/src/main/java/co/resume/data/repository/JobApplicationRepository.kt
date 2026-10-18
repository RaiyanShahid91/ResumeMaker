package co.resume.data.repository

import co.resume.data.local.dao.JobApplicationDao
import co.resume.data.local.entity.JobApplicationEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface JobApplicationRepository {
    fun observeAll(): Flow<List<JobApplicationEntity>>
    suspend fun get(id: Long): JobApplicationEntity?
    /** Inserts when [application]'s id is 0, otherwise updates. Returns the row id. */
    suspend fun save(application: JobApplicationEntity): Long
    suspend fun delete(id: Long)
}

class JobApplicationRepositoryImpl @Inject constructor(
    private val dao: JobApplicationDao
) : JobApplicationRepository {

    override fun observeAll(): Flow<List<JobApplicationEntity>> = dao.observeAll()

    override suspend fun get(id: Long): JobApplicationEntity? = dao.getById(id)

    override suspend fun save(application: JobApplicationEntity): Long {
        val stamped = application.copy(updatedAt = System.currentTimeMillis())
        return if (stamped.id == 0L) {
            dao.insert(stamped)
        } else {
            dao.update(stamped)
            stamped.id
        }
    }

    override suspend fun delete(id: Long) = dao.delete(id)
}
