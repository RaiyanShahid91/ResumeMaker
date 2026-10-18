package co.resume.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Fallbacks for when Play's in-app update API can't be used (see UpdateViewModel). */
object VersionCheckUtils {

    private const val PACKAGE_NAME = "co.resumeai"

    /** Opens FileForge's page in the Play Store app (or the web page when Play isn't installed). */
    fun openPlayStore(context: Context) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PACKAGE_NAME")))
        } catch (e: ActivityNotFoundException) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PACKAGE_NAME"))
            )
        }
    }
}
