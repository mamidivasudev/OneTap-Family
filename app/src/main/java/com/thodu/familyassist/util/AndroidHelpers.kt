package com.thodu.familyassist.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.thodu.familyassist.R
import com.thodu.familyassist.data.PayDraft
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream

fun toast(context: Context, @StringRes res: Int) {
    Toast.makeText(context, res, Toast.LENGTH_LONG).show()
}

/** Calls [phone]. [direct] = true dials immediately (needs CALL_PHONE); false opens the dialer. */
fun placeCall(context: Context, phone: String, direct: Boolean) {
    if (phone.isBlank()) {
        toast(context, R.string.no_phone)
        return
    }
    val uri = Uri.parse("tel:" + Uri.encode(phone.trim()))
    val intent = Intent(if (direct) Intent.ACTION_CALL else Intent.ACTION_DIAL, uri)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_DIAL, uri))
        } catch (_: Exception) {
            toast(context, R.string.no_phone)
        }
    }
}

/**
 * Opens the Focus contact's WhatsApp chat directly so the user can tap the Video Call icon
 * at the top right. (Recent Android/WhatsApp versions silently ignore third-party direct VoIP
 * contact-URI intents, so opening the direct chat is the reliable path.)
 */
fun startWhatsAppVideoCall(context: Context, phone: String) {
    if (phone.isBlank()) {
        toast(context, R.string.no_phone)
        return
    }
    val waPkg = findWhatsAppPackage(context)
    if (waPkg == null) {
        toast(context, R.string.no_whatsapp)
        return
    }
    val digits = normalizeWhatsAppDigits(phone)
    if (digits.isEmpty()) {
        toast(context, R.string.no_phone)
        return
    }

    for (uriStr in listOf("whatsapp://send?phone=$digits", "https://api.whatsapp.com/send?phone=$digits")) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
            setPackage(waPkg)
        }
        try {
            context.startActivity(intent)
            return
        } catch (_: Exception) {
            // try next URI
        }
    }
    toast(context, R.string.no_whatsapp)
}

/** Normalizes a phone number into international digits (defaults 10-digit numbers to India +91). */
fun normalizeWhatsAppDigits(phone: String): String {
    val digits = phone.filter { it.isDigit() }
    return when {
        digits.length == 10 -> "91$digits"
        digits.length == 11 && digits.startsWith("0") -> "91" + digits.drop(1)
        else -> digits
    }
}

private fun findWhatsAppPackage(context: Context): String? {
    val pm = context.packageManager
    for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
        try {
            pm.getPackageInfo(pkg, 0)
            return pkg
        } catch (_: PackageManager.NameNotFoundException) {
            // try next
        }
    }
    return null
}

/**
 * Opens WhatsApp pre-addressed to [phone] (when possible) with [message] and optional [imageFile].
 * Falls back to WhatsApp's contact picker or the system share sheet if direct-chat extras are blocked.
 */
fun shareToWhatsApp(
    context: Context,
    phone: String,
    message: String,
    imageFile: File? = null,
) {
    val waPkg = findWhatsAppPackage(context)
    val digits = normalizeWhatsAppDigits(phone)
    val jid = if (digits.isNotEmpty()) "$digits@s.whatsapp.net" else null

    if (imageFile != null && imageFile.exists()) {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile,
        )
        val mime = if (imageFile.name.endsWith(".mp4", ignoreCase = true)) "video/mp4" else "image/jpeg"
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        if (waPkg != null) {
            if (jid != null) {
                val direct = Intent(baseIntent).apply {
                    setPackage(waPkg)
                    putExtra("jid", jid)
                }
                try {
                    context.startActivity(direct)
                    return
                } catch (_: Exception) {
                    // fall back to WhatsApp picker
                }
            }
            val picker = Intent(baseIntent).apply { setPackage(waPkg) }
            try {
                context.startActivity(picker)
                return
            } catch (_: Exception) {
                // fall back to system chooser
            }
        }

        try {
            context.startActivity(Intent.createChooser(baseIntent, context.getString(R.string.share_whatsapp)))
        } catch (_: ActivityNotFoundException) {
            toast(context, R.string.no_whatsapp)
        }
        return
    }

    // Text-only share (e.g. cab, location, SOS): fall back to SMS if offline
    if (!isInternetAvailable(context) && phone.isNotBlank()) {
        toast(context, R.string.offline_sms_fallback)
        sendSms(context, phone, message)
        return
    }

    if (waPkg != null && digits.isNotEmpty()) {
        val url = "https://api.whatsapp.com/send?phone=$digits&text=${Uri.encode(message)}"
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage(waPkg)
        }
        try {
            context.startActivity(viewIntent)
            return
        } catch (_: Exception) {
            // fall through
        }
    }

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
        if (waPkg != null) setPackage(waPkg)
    }
    try {
        context.startActivity(sendIntent)
    } catch (_: ActivityNotFoundException) {
        try {
            val generic = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(generic, context.getString(R.string.share_whatsapp)))
        } catch (_: ActivityNotFoundException) {
            toast(context, R.string.no_whatsapp)
        }
    }
}

fun isInternetAvailable(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) {
        true
    }
}

fun sendSms(context: Context, phone: String, message: String) {
    val clean = phone.trim()
    val uri = Uri.parse("smsto:" + Uri.encode(clean))
    val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
        putExtra("sms_body", message)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        toast(context, R.string.no_sms_app)
    }
}

/** Copies a picked gallery image to filesDir/avatars/ scaled to 256px for family member avatars. */
fun saveAvatarUri(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "avatars").apply { mkdirs() }
        val file = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null
        val maxDim = 256
        val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        if (scaled != decoded) decoded.recycle()
        file.absolutePath
    } catch (_: Exception) {
        null
    }
}

/** Saves a camera bitmap into cacheDir/shared_images/ for FileProvider sharing. */
fun saveShareBitmap(context: Context, bitmap: Bitmap): String? {
    return try {
        val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        // Clean old snapshots so cache doesn't grow
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
        val file = File(dir, "qr_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        file.absolutePath
    } catch (_: Exception) {
        null
    }
}

fun buildPayMessage(draft: PayDraft, amount: String?): String {
    val lines = mutableListOf("Please help me pay:")
    if (draft.name.isNotBlank()) lines += "Shop: ${draft.name}"
    if (draft.vpa.isNotBlank()) lines += "UPI ID: ${draft.vpa}"
    if (!amount.isNullOrBlank()) lines += "Amount: ₹$amount"
    if (draft.note.isNotBlank()) lines += "Note: ${draft.note}"
    if (draft.vpa.isBlank() && draft.name.isBlank()) {
        lines += "(QR photo attached)"
    }
    return lines.joinToString("\n")
}

fun buildCabMessage(destination: String, lat: Double?, lng: Double?, batteryPct: Int? = null): String {
    val lines = mutableListOf(
        "Please book a cab for me:",
        "Destination: $destination",
    )
    if (lat != null && lng != null) {
        lines += "Pickup location: https://maps.google.com/?q=$lat,$lng"
    } else {
        lines += "Pickup location: (GPS not available, please call me)"
    }
    if (batteryPct != null) lines += "Phone battery: $batteryPct%"
    return lines.joinToString("\n")
}

fun buildPhotoHelpMessage(note: String): String {
    val clean = note.trim()
    return if (clean.isNotEmpty()) {
        "Please check this for me:\n$clean"
    } else {
        "Please check this photo and help me."
    }
}

fun buildLocationMessage(lat: Double?, lng: Double?, batteryPct: Int?): String {
    val lines = mutableListOf("Here is my current location:")
    if (lat != null && lng != null) {
        lines += "https://maps.google.com/?q=$lat,$lng"
    } else {
        lines += "(GPS not available, please call me)"
    }
    if (batteryPct != null) lines += "Phone battery: $batteryPct%"
    return lines.joinToString("\n")
}

fun buildSosMessage(lat: Double?, lng: Double?, batteryPct: Int?): String {
    val lines = mutableListOf("URGENT: I need help! Please call me immediately.")
    if (lat != null && lng != null) {
        lines += "My location: https://maps.google.com/?q=$lat,$lng"
    }
    if (batteryPct != null) lines += "Phone battery: $batteryPct%"
    return lines.joinToString("\n")
}

fun getBatteryPercent(context: Context): Int? {
    return try {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return null
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        if (pct in 0..100) pct else null
    } catch (_: Exception) {
        null
    }
}

fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
suspend fun fetchBestLocation(context: Context): Location? {
    if (!hasLocationPermission(context)) return null
    return withTimeoutOrNull(15_000) {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                CancellationTokenSource().token,
            ).await() ?: client.lastLocation.await()
        } catch (_: Exception) {
            null
        }
    }
}

/** Speech-recognition intent in the app's language (Telugu / Hindi / English-India). */
fun speechIntent(context: Context, prompt: String): Intent {
    val tag = when (com.thodu.familyassist.data.Prefs(context).language) {
        "te" -> "te-IN"
        "hi" -> "hi-IN"
        else -> "en-IN"
    }
    return Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, tag)
        putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, prompt)
    }
}

object Feedback {
    fun tap(context: Context) {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 200)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tone.release() }, 400)
        } catch (_: Exception) {
        }
        try {
            val vibrator = ContextCompat.getSystemService(context, Vibrator::class.java)
            vibrator?.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
    }
}
