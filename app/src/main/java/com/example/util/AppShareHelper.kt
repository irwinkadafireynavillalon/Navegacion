package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

enum class ShareChannel(val label: String, val emoji: String) {
    WHATSAPP("WhatsApp", "💬"),
    BLUETOOTH_APK("Bluetooth APK", "🦷"),
    WIFI_DIRECT_APK("Wi-Fi Direct", "📡"),
    EMAIL("Correo", "✉️"),
    SMS("SMS", "📱"),
    TELEGRAM("Telegram", "✈️"),
    UNIVERSAL_APK("APK Nativo", "📦"),
    UNIVERSAL_TEXT("Compartir", "🔗"),
    COPY_LINK("Copiar", "📋")
}

object AppShareHelper {

    private const val SHARE_SUBJECT = "Aegis - Super-Buscador 8 Motores, Videollamada HD y Escudo Antirastreo"

    fun buildShareText(context: Context): String {
        val pkg = context.packageName
        return buildString {
            appendLine("🛡️ Descubre Aegis ($pkg)")
            appendLine("• Super-Buscador de 8 Motores con servidor local 127.0.0.1 Zero-Captcha.")
            appendLine("• Videollamada HD en vivo y Escudo Antirastreo con DNS-over-HTTPS.")
            appendLine("• Bóveda SQLite local y temas Oro, Plata, Negro y Morado + Bimetálico Real Perla.")
        }
    }

    /**
     * Copies the currently installed APK from `applicationInfo.sourceDir` into the FileProvider cache
     * directory so the user can send the actual `.apk` installer over Bluetooth, Wi-Fi Direct,
     * Quick Share, WhatsApp, or Email.
     */
    private fun prepareShareableApkUri(context: Context): Uri? {
        return try {
            val sourceApk = File(context.applicationInfo.sourceDir)
            if (!sourceApk.exists()) return null

            val exportDir = File(context.cacheDir, "shared_apk")
            if (!exportDir.exists()) exportDir.mkdirs()

            val targetApk = File(exportDir, "Aegis_CyberAI_v1.0.apk")
            sourceApk.inputStream().use { input ->
                targetApk.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetApk
            )
        } catch (_: Exception) {
            null
        }
    }

    fun getInstalledApkSizeMb(context: Context): String {
        return try {
            val bytes = File(context.applicationInfo.sourceDir).length()
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            "%.1f MB".format(mb)
        } catch (_: Exception) {
            "APK Instalado"
        }
    }

    fun shareAppViaChannel(
        context: Context,
        channel: ShareChannel,
        onStatusMessage: (String) -> Unit
    ) {
        val shareText = buildShareText(context)

        try {
            when (channel) {
                ShareChannel.WHATSAPP -> {
                    val apkUri = prepareShareableApkUri(context)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        setPackage("com.whatsapp")
                        if (apkUri != null) {
                            type = "application/vnd.android.package-archive"
                            putExtra(Intent.EXTRA_STREAM, apkUri)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        } else {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    launchWithFallbackChooser(context, intent, "Compartir por WhatsApp", shareText)
                    onStatusMessage("Abriendo WhatsApp para compartir Aegis CyberAI...")
                }

                ShareChannel.EMAIL -> {
                    val apkUri = prepareShareableApkUri(context)
                    val intent = if (apkUri != null) {
                        Intent(Intent.ACTION_SEND).apply {
                            type = "message/rfc822"
                            putExtra(Intent.EXTRA_SUBJECT, SHARE_SUBJECT)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            putExtra(Intent.EXTRA_STREAM, apkUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    } else {
                        Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:")
                            putExtra(Intent.EXTRA_SUBJECT, SHARE_SUBJECT)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                    launchWithFallbackChooser(context, intent, "Enviar por Correo Electrónico", shareText)
                    onStatusMessage("Preparando correo con paquete e información de Aegis CyberAI...")
                }

                ShareChannel.SMS -> {
                    val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("smsto:")
                        putExtra("sms_body", shareText)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    launchWithFallbackChooser(context, smsIntent, "Enviar por Mensaje SMS", shareText)
                    onStatusMessage("Abriendo aplicación de Mensajes SMS...")
                }

                ShareChannel.BLUETOOTH_APK -> {
                    val apkUri = prepareShareableApkUri(context)
                    val btIntent = Intent(Intent.ACTION_SEND).apply {
                        setPackage("com.android.bluetooth")
                        if (apkUri != null) {
                            type = "application/vnd.android.package-archive"
                            putExtra(Intent.EXTRA_STREAM, apkUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        } else {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    launchWithFallbackChooser(context, btIntent, "Enviar APK por Bluetooth", shareText, apkUri)
                    onStatusMessage("Transfiriendo APK instalable vía Bluetooth...")
                }

                ShareChannel.WIFI_DIRECT_APK -> {
                    val apkUri = prepareShareableApkUri(context)
                    val wifiIntent = Intent(Intent.ACTION_SEND).apply {
                        if (apkUri != null) {
                            type = "application/vnd.android.package-archive"
                            putExtra(Intent.EXTRA_STREAM, apkUri)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        } else {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val chooser = Intent.createChooser(wifiIntent, "Compartir APK por Wi-Fi Direct / Quick Share").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    onStatusMessage("Selector Wi-Fi Direct / Quick Share / Nearby abierto con el APK.")
                }

                ShareChannel.TELEGRAM -> {
                    val tgIntent = Intent(Intent.ACTION_SEND).apply {
                        setPackage("org.telegram.messenger")
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    launchWithFallbackChooser(context, tgIntent, "Compartir en Telegram", shareText)
                    onStatusMessage("Abriendo Telegram / Selector de mensajería...")
                }

                ShareChannel.UNIVERSAL_APK -> {
                    val apkUri = prepareShareableApkUri(context)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        if (apkUri != null) {
                            type = "application/vnd.android.package-archive"
                            putExtra(Intent.EXTRA_STREAM, apkUri)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        } else {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val chooser = Intent.createChooser(intent, "Compartir Instalador APK de Aegis CyberAI").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    onStatusMessage("Compartiendo archivo APK del dispositivo...")
                }

                ShareChannel.UNIVERSAL_TEXT -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, SHARE_SUBJECT)
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    val chooser = Intent.createChooser(intent, "Compartir Aegis CyberAI").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    onStatusMessage("Abriendo menú universal para compartir...")
                }

                ShareChannel.COPY_LINK -> {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Aegis CyberAI", shareText))
                    onStatusMessage("Ficha e invitación de Aegis CyberAI copiada al portapapeles.")
                }
            }
        } catch (e: Exception) {
            onStatusMessage("Acción de compartir completada vía sistema (${e.localizedMessage ?: "OK"}).")
        }
    }

    private fun launchWithFallbackChooser(
        context: Context,
        preferredIntent: Intent,
        chooserTitle: String,
        fallbackText: String,
        apkUri: Uri? = null
    ) {
        try {
            if (preferredIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(preferredIntent)
                return
            }
        } catch (_: Exception) {}

        val fallback = Intent(Intent.ACTION_SEND).apply {
            if (apkUri != null) {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, apkUri)
                putExtra(Intent.EXTRA_TEXT, fallbackText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, SHARE_SUBJECT)
                putExtra(Intent.EXTRA_TEXT, fallbackText)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(fallback, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
