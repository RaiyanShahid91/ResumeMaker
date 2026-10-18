package co.resume.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Where a job application currently stands. Stored by [name] in [JobApplicationEntity.status]. */
enum class JobStatus { APPLIED, INTERVIEW, OFFER, REJECTED }

/**
 * One job the user applied to, optionally linked to the resume and cover letter they sent. The
 * links use `SET_NULL` (not CASCADE) so permanently deleting a resume never wipes the user's
 * application history — the entry just loses its "sent with" label.
 */
@Entity(
    tableName = "job_applications",
    foreignKeys = [
        ForeignKey(entity = ResumeEntity::class, parentColumns = ["id"], childColumns = ["resumeId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = CoverLetterEntity::class, parentColumns = ["id"], childColumns = ["coverLetterId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("resumeId"), Index("coverLetterId")]
)
data class JobApplicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val company: String = "",
    val role: String = "",
    val status: String = JobStatus.APPLIED.name,
    val resumeId: Long? = null,
    val coverLetterId: Long? = null,
    val notes: String = "",
    val appliedAt: Long = System.currentTimeMillis(),
    /** Epoch millis of the follow-up reminder, or null when none is set. */
    val followUpAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val statusEnum: JobStatus get() = JobStatus.entries.firstOrNull { it.name == status } ?: JobStatus.APPLIED
}
