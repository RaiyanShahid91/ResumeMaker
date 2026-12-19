package co.resume.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Asks Google Play to show its rating sheet. Play decides whether it actually appears (it limits
 * how often) and never says which, so nothing in the app may depend on the outcome.
 */
object InAppReview {
    fun ask(context: Context) {
        var current: Context? = context
        while (current is ContextWrapper && current !is Activity) current = current.baseContext
        val activity = current as? Activity ?: return
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnSuccessListener { info ->
            if (!activity.isFinishing) manager.launchReviewFlow(activity, info)
        }
    }
}
