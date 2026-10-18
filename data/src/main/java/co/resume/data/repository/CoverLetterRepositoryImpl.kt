package co.resume.data.repository

import co.resume.data.local.dao.CoverLetterDao
import co.resume.data.local.entity.CoverLetterEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class CoverLetterRepositoryImpl @Inject constructor(
    private val coverLetterDao: CoverLetterDao
) : CoverLetterRepository {

    override fun observeAllCoverLetters(): Flow<List<CoverLetterEntity>> = coverLetterDao.observeAll()

    override fun observeCoverLetter(id: Long): Flow<CoverLetterEntity?> = coverLetterDao.observeById(id)

    override suspend fun createCoverLetter(): Long = coverLetterDao.insert(CoverLetterEntity())

    override suspend fun updateCoverLetter(coverLetter: CoverLetterEntity) {
        coverLetterDao.update(coverLetter.copy(updatedAt = System.currentTimeMillis()))
    }

    override suspend fun duplicateCoverLetter(id: Long): Long {
        val original = coverLetterDao.observeById(id).first() ?: return -1
        val now = System.currentTimeMillis()
        val baseTitle = original.title.ifBlank { original.jobTitle.ifBlank { original.companyName } }
        return coverLetterDao.insert(
            original.copy(
                id = 0,
                title = if (baseTitle.isBlank()) "(Copy)" else "$baseTitle (Copy)",
                createdAt = now,
                updatedAt = now
            )
        )
    }

    override suspend fun deleteCoverLetter(id: Long) = coverLetterDao.delete(id)
}
