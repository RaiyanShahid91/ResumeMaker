package co.resume.data.repository

import co.resume.data.local.entity.CoverLetterEntity
import kotlinx.coroutines.flow.Flow

interface CoverLetterRepository {
    fun observeAllCoverLetters(): Flow<List<CoverLetterEntity>>
    fun observeCoverLetter(id: Long): Flow<CoverLetterEntity?>
    suspend fun createCoverLetter(): Long
    suspend fun updateCoverLetter(coverLetter: CoverLetterEntity)
    /** Inserts a copy of [id] titled "… (Copy)" and returns the new id, or -1 if [id] doesn't exist. */
    suspend fun duplicateCoverLetter(id: Long): Long
    suspend fun deleteCoverLetter(id: Long)
}
