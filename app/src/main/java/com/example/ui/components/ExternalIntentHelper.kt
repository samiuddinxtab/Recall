package com.example.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Zero-permission external intent launchers and offline UPI QR utilities for
 * UPI tipping, GitHub links, and pre-filled developer email feedback.
 */
object ExternalIntentHelper {

    const val GITHUB_REPO_URL = "https://github.com/samiuddinxtab/Recall"
    const val GITHUB_ISSUES_URL = "https://github.com/samiuddinxtab/Recall/issues/new"
    const val GITHUB_PRIVACY_POLICY_URL = "https://github.com/samiuddinxtab/Recall/blob/main/PRIVACY_POLICY.md"
    const val DEVELOPER_EMAIL = "samiuddinxtab@gmail.com"
    const val UPI_VPA = "samiuddin.own@indie"
    const val UPI_PAYEE_NAME = "Samiuddin"

    /**
     * Standard static UPI URI containing mandatory payee parameters (pa, pn, cu).
     * Omits merchant-only parameters (tn, tr, mc) for broadest compatibility.
     */
    fun buildUpiUri(
        vpa: String = UPI_VPA,
        payeeName: String = UPI_PAYEE_NAME
    ): Uri {
        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", vpa)
            .appendQueryParameter("pn", payeeName)
            .appendQueryParameter("cu", "INR")
            .build()
    }

    /**
     * Renders a crisp, high-contrast black-on-white UPI QR code bitmap completely offline.
     */
    fun generateUpiQrBitmap(
        payload: String = buildUpiUri().toString(),
        sizePx: Int = 720
    ): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    fun launchUpiTip(
        context: Context,
        vpa: String = UPI_VPA,
        payeeName: String = UPI_PAYEE_NAME,
        onFallbackCopied: (String) -> Unit
    ) {
        val intent = Intent(Intent.ACTION_VIEW, buildUpiUri(vpa = vpa, payeeName = payeeName)).apply {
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

    /**
     * Exports the offline-generated UPI QR PNG to app cache and opens the system share sheet
     * so users can save or upload it straight into BHIM / GPay / PhonePe ("Scan from Gallery").
     */
    suspend fun shareUpiQr(
        context: Context,
        vpa: String = UPI_VPA,
        payeeName: String = UPI_PAYEE_NAME,
        onFallbackCopied: (String) -> Unit
    ) {
        try {
            val sendIntent = withContext(Dispatchers.IO) {
                val qrDir = File(context.cacheDir, "qr").apply { mkdirs() }
                val qrFile = File(qrDir, "recall_upi_qr.png")
                val bitmap = generateUpiQrBitmap(buildUpiUri(vpa = vpa, payeeName = payeeName).toString())
                FileOutputStream(qrFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    qrFile
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_TEXT, vpa)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            val chooser = Intent.createChooser(
                sendIntent,
                context.getString(R.string.about_upi_share_title)
            ).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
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
