package com.example.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import com.example.R

/**
 * Zero-permission external intent launchers for UPI tipping, GitHub links,
 * and pre-filled developer email feedback with clipboard fallbacks.
 */
object ExternalIntentHelper {

    const val GITHUB_REPO_URL = "https://github.com/samiuddinxtab/Recall"
    const val GITHUB_ISSUES_URL = "https://github.com/samiuddinxtab/Recall/issues/new"
    const val DEVELOPER_EMAIL = "samiuddinxtab@gmail.com"
    const val UPI_VPA = "samiuddin.own@indie"
    const val UPI_PAYEE_NAME = "Samiuddin"

    fun buildUpiUri(
        vpa: String = UPI_VPA,
        payeeName: String = UPI_PAYEE_NAME,
        note: String = "Tip for Recall Calculator"
    ): Uri {
        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", vpa)
            .appendQueryParameter("pn", payeeName)
            .appendQueryParameter("tn", note)
            .appendQueryParameter("cu", "INR")
            .build()
    }

    fun launchUpiTip(
        context: Context,
        vpa: String = UPI_VPA,
        payeeName: String = UPI_PAYEE_NAME,
        note: String = context.getString(R.string.about_upi_note),
        onFallbackCopied: (String) -> Unit
    ) {
        val intent = Intent(Intent.ACTION_VIEW, buildUpiUri(vpa = vpa, payeeName = payeeName, note = note)).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            ClipboardHelper.copyText(context, "UPI ID", vpa)
            onFallbackCopied(context.getString(R.string.about_upi_fallback_copied))
        } catch (_: SecurityException) {
            ClipboardHelper.copyText(context, "UPI ID", vpa)
            onFallbackCopied(context.getString(R.string.about_upi_fallback_copied))
        }
    }

    fun openUrl(
        context: Context,
        url: String,
        onFallbackCopied: (String) -> Unit
    ) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            ClipboardHelper.copyText(context, context.getString(R.string.app_name), url)
            onFallbackCopied(context.getString(R.string.about_browser_fallback_copied))
        } catch (_: SecurityException) {
            ClipboardHelper.copyText(context, context.getString(R.string.app_name), url)
            onFallbackCopied(context.getString(R.string.about_browser_fallback_copied))
        }
    }

    fun contactDeveloper(
        context: Context,
        email: String = DEVELOPER_EMAIL,
        onFallbackCopied: (String) -> Unit
    ) {
        val subject = context.getString(R.string.about_email_subject, BuildConfig.VERSION_NAME)
        val body = context.getString(
            R.string.about_email_body,
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
            Build.MANUFACTURER,
            Build.MODEL,
            Build.VERSION.RELEASE,
            Build.VERSION.SDK_INT
        )
        val mailtoUri = Uri.parse(
            "mailto:${Uri.encode(email)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        )
        val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            ClipboardHelper.copyText(context, "Email", email)
            onFallbackCopied(context.getString(R.string.about_email_fallback_copied))
        } catch (_: SecurityException) {
            ClipboardHelper.copyText(context, "Email", email)
            onFallbackCopied(context.getString(R.string.about_email_fallback_copied))
        }
    }
}
