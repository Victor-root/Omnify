package com.looker.droidify.utility.diagnostics

import android.content.Context
import android.content.res.Resources
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.utility.common.SdkCheck
import java.util.Locale

/**
 * Writes to [DiagnosticLog] which language a context's texts come out in, beside what the application, the
 * device and Java each say. Texts shown by a view model go through the application's context and those on
 * screen through the activity's: reported in two languages at once on a phone running Android 10.
 */
object LanguageReport {

    fun log(context: Context, moment: String) {
        if (!BuildConfig.DIAGNOSTICS) return
        val application = context.applicationContext
        DiagnosticLog.log(
            "Language, $moment: here ${describe(context.resources)}, application ${describe(application.resources)}, " +
                "device ${locales(Resources.getSystem())}, Java ${Locale.getDefault()}",
        )
    }

    /** The languages asked for, the text they really give, and which copy of the resources it is. */
    private fun describe(resources: Resources): String =
        "${locales(resources)} \"${resources.getString(R.string.install)}\" " +
            "(#${System.identityHashCode(resources.assets).toString(16)})"

    private fun locales(resources: Resources): String =
        if (SdkCheck.isNougat) {
            resources.configuration.locales.toLanguageTags()
        } else {
            @Suppress("DEPRECATION")
            resources.configuration.locale.toString()
        }
}
