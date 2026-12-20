package com.example.nova.shield

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import java.io.ByteArrayInputStream
import java.io.File
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.zip.ZipFile

/** Reads an APK without installing it: who made it, what it asks for, and what is hidden inside. */
object ApkInspector {

    @Suppress("DEPRECATION")
    private fun archiveInfo(pm: PackageManager, path: String, flags: Int): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageArchiveInfo(path, flags)
        }
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun installedInfo(pm: PackageManager, pkg: String, flags: Int): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageInfo(pkg, flags)
        }
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun signersOf(info: PackageInfo): Array<Signature>? =
        if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures

    private fun signingFlag(): Int =
        if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES

    private fun subjectOf(sig: Signature): String? = try {
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(sig.toByteArray())) as X509Certificate
        cert.subjectX500Principal.name
    } catch (e: Exception) {
        null
    }

    private class ZipFacts(val dexCount: Int, val payloads: List<String>)

    private fun scanZip(apk: File): ZipFacts {
        var dex = 0
        val payloads = ArrayList<String>()
        try {
            ZipFile(apk).use { zip ->
                val entries = zip.entries()
                var seen = 0
                while (entries.hasMoreElements() && seen++ < 20_000) {
                    val name = entries.nextElement().name
                    val lower = name.lowercase()
                    if (!name.contains('/') && lower.startsWith("classes") && lower.endsWith(".dex")) {
                        dex++
                    } else if ((lower.startsWith("assets/") || lower.startsWith("res/raw/")) &&
                        (lower.endsWith(".apk") || lower.endsWith(".dex") || lower.endsWith(".jar") || lower.endsWith(".so"))
                    ) {
                        if (payloads.size < 5) payloads += name
                    }
                }
            }
        } catch (e: Exception) {
            // unreadable zip: the manifest check below will already have failed
        }
        return ZipFacts(dex, payloads)
    }

    /** Returns null if this is not a readable Android app. */
    fun inspect(ctx: Context, apk: File): ApkFacts? {
        val pm = ctx.packageManager
        val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or signingFlag()
        val info = archiveInfo(pm, apk.path, flags) ?: return null
        val app = info.applicationInfo ?: return null
        app.sourceDir = apk.path
        app.publicSourceDir = apk.path

        val label = try {
            app.loadLabel(pm).toString().ifBlank { info.packageName }
        } catch (e: Exception) {
            info.packageName
        }

        val signers = signersOf(info)
        val signer = signers?.firstOrNull()
        val signerHash = signer?.let { Hashing.sha256(it.toByteArray()) }

        val installed = installedInfo(pm, info.packageName, signingFlag())
        val installedHashes = installed?.let { i ->
            signersOf(i)?.map { Hashing.sha256(it.toByteArray()) } ?: emptyList()
        }

        val zip = scanZip(apk)
        return ApkFacts(
            packageName = info.packageName,
            label = label,
            versionName = info.versionName ?: "",
            permissions = info.requestedPermissions?.toList() ?: emptyList(),
            accessibilityService = info.services?.any { it.permission == "android.permission.BIND_ACCESSIBILITY_SERVICE" } == true,
            deviceAdmin = info.receivers?.any { it.permission == "android.permission.BIND_DEVICE_ADMIN" } == true,
            notificationListener = info.services?.any { it.permission == "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" } == true,
            debuggable = (app.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
            targetSdk = app.targetSdkVersion,
            signerSha256 = signerHash,
            signerSubject = signer?.let { subjectOf(it) },
            installedSignerSha256 = installedHashes,
            embeddedPayloads = zip.payloads,
            dexCount = zip.dexCount
        )
    }
}
