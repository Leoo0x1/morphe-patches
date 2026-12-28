package app.leoo0x1.patches.all.misc.gms

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.InstructionLocation.MatchAfterWithin
import app.morphe.patcher.StringComparisonType
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.InstallerType
import app.morphe.patcher.patch.PatchAvailability
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.replaceStrings
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.string
import app.morphe.patcher.util.addMethod
import app.morphe.patcher.util.proxy.mutableTypes.MutableField.Companion.toMutable
import app.morphe.patcher.util.registersUsed
import app.morphe.patcher.util.returnEarly
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.immutable.ImmutableField
import java.security.MessageDigest

/** Morphe MicroG 8.0 and later registers its services under this vendor group instead of "com.google". */
private const val MICROG_VENDOR_GROUP_ID = "app.morphe"
private const val MICROG_PACKAGE_NAME = "$MICROG_VENDOR_GROUP_ID.android.gms"

/**
 * Google Play services availability check. It verifies the Play services package signature,
 * which microG cannot pass because it is not signed by Google. Returning success avoids
 * SERVICE_INVALID and lets the app connect to microG.
 * The fingerprint follows shared/misc/gms of MorpheApp/morphe-patches (GPLv3).
 */
private object GooglePlayServicesAvailabilityFingerprint : Fingerprint(
    returnType = "I",
    parameters = listOf("L", "I"),
    filters = listOf(
        string("MetadataValueReader"),
        string("This should never happen."),
        string("com.google.android.gms"),
    ),
)

/** App-level "Google Play Services not available" check, when the app has one. */
private object ServiceCheckFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "I"),
    strings = listOf("Google Play Services not available"),
)

/**
 * A cached push token, saved as JSON with the app version it was saved with.
 * The fingerprints follow shared/misc/gms of MorpheApp/morphe-patches (GPLv3).
 */
private class FirebaseLoadTokenFingerprint(private val logTag: String) : Fingerprint(
    returnType = "L",
    filters = listOf(
        string("appVersion"),
        string("Failed to parse token: "),
        string(logTag),
    ),
)

/**
 * Saves a push token as JSON with its app version.
 * No return type is declared: newer Firebase returns void, older versions return the JSON string.
 */
private class FirebaseSaveTokenFingerprint(private val logTag: String) : Fingerprint(
    filters = listOf(
        string("appVersion"),
        methodCall(
            smali = "Lorg/json/JSONObject;->put(Ljava/lang/String;Ljava/lang/Object;)Lorg/json/JSONObject;",
            location = MatchAfterImmediately(),
        ),
        string("Failed to encode token: "),
        string(logTag),
    ),
)

/** Checks if a cached push token is older than 7 days or was saved by another app version. */
private class FirebaseTokenVersionCheckFingerprint(private val tokenClass: String) : Fingerprint(
    filters = listOf(
        fieldAccess(opcode = Opcode.SGET_WIDE, definingClass = tokenClass, type = "J"),
        methodCall(
            smali = "Ljava/lang/String;->equals(Ljava/lang/Object;)Z",
            location = MatchAfterWithin(6),
        ),
    ),
)

private const val GMS_INSTALL_TIME_FIELD = "morpheGmsInstallTime"
private const val INIT_PUSH_TOKEN_VERSION_METHOD = "morpheInitPushTokenVersion"
private const val GET_PUSH_TOKEN_VERSION_METHOD = "morpheGetPushTokenVersion"
private const val IS_PUSH_TOKEN_VERSION_CURRENT_METHOD = "morpheIsPushTokenVersionCurrent"

/**
 * Package names and the Google account type that microG answers to under its own name.
 * They are replaced exactly, because the same prefix is also part of class and interface
 * names, which stay untouched.
 */
private val GMS_PACKAGES = setOf(
    "com.google",
    "com.google.android.gms",
    "com.google.android.gsf",
    "com.google.android.c2dm",
)

/** Content provider URIs, microG hosts the same providers under its vendor group. */
private val GMS_URI_PREFIXES = listOf(
    "content://com.google.android.gms",
    "content://com.google.android.gsf",
    "content://com.google.settings",
)

private fun String.toMicroG() = replace("com.google", MICROG_VENDOR_GROUP_ID)

/**
 * SHA-1 of the certificate the APK is signed with, as lower case hex.
 * Returned null if the APK has no signature to read.
 */
private fun originalSignatureSha1(): String? =
    packageMetadata.signingCertificates.values
        .flatten()
        .firstOrNull()
        ?.encoded
        ?.let { MessageDigest.getInstance("SHA-1").digest(it) }
        ?.joinToString("") { "%02x".format(it) }

@Suppress("unused")
val microGSupportPatch = patch(
    name = "MicroG support",
    description = "Redirects Play services to Morphe MicroG, so the app uses microG on devices " +
        "without Google Play services. Morphe MicroG must be installed.\n" +
        "Apps that refuse to run without the original Play services signature may need " +
        "their own patch as well.",
    // Universal patches are not enabled by default. An app without Play services
    // references fails the patch instead of being patched for nothing.
    default = false,
) {
    // A root mount keeps the original signature and can ship Play services itself.
    // The resolver is authoritative in the manager, `default = false` is not consulted when one
    // is present, so non-mount installers have to answer DISABLED to stay unticked.
    availability { installer, _ ->
        if (installer == InstallerType.MOUNT) PatchAvailability.UNAVAILABLE else PatchAvailability.DISABLED
    }

    execute {
        // The Google-signed Play services check always fails for microG, so skip it.
        GooglePlayServicesAvailabilityFingerprint.methodOrNull?.returnEarly(0)
        ServiceCheckFingerprint.methodOrNull?.returnEarly()

        // Point every Play services package, permission, action and authority at microG.
        val replaced = replaceStrings(
            GMS_PACKAGES.map { string(it) } +
                GMS_NAMES.map { string(it) } +
                GMS_URI_PREFIXES.map { string(it, StringComparisonType.STARTS_WITH) },
        ) { _, _, value -> value.toMicroG() }

        if (replaced == 0) {
            throw PatchException("This app does not use Google Play services.")
        }

        // A push token only works with the GmsCore install that issued it, but Firebase keeps
        // using a cached token until the app is updated. Store the GmsCore install time with the
        // saved token version so replacing GmsCore forces a fresh push registration.
        val patchedTokenClasses = mutableSetOf<String>()
        arrayOf("FirebaseMessaging", "FirebaseInstanceId").forEach { client ->
            val saveMatch = FirebaseSaveTokenFingerprint(client).matchOrNull()
            val loadMatch = FirebaseLoadTokenFingerprint(client).matchOrNull()
            if (saveMatch == null && loadMatch == null) return@forEach

            val tokenClass = loadMatch?.method?.returnType ?: saveMatch!!.method.definingClass
            if (!tokenClass.startsWith("L")) return@forEach
            val tokenClassDef = saveMatch?.classDef ?: loadMatch!!.classDef

            if (patchedTokenClasses.add(tokenClass)) {
                if (tokenClassDef.staticFields.none { it.name == GMS_INSTALL_TIME_FIELD }) {
                    tokenClassDef.staticFields.add(
                        ImmutableField(
                            tokenClass,
                            GMS_INSTALL_TIME_FIELD,
                            "J",
                            AccessFlags.PRIVATE.value or AccessFlags.STATIC.value,
                            null,
                            null,
                            null,
                        ).toMutable()
                    )
                }

                if (tokenClassDef.methods.none { it.name == INIT_PUSH_TOKEN_VERSION_METHOD }) {
                    tokenClassDef.addMethod(
                        name = INIT_PUSH_TOKEN_VERSION_METHOD,
                        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
                        returnType = "V",
                        parameters = listOf("Landroid/content/Context;"),
                        smali = """
                            :try_start
                            invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;
                            move-result-object v0
                            const-string v1, "$MICROG_PACKAGE_NAME"
                            const/4 v2, 0x0
                            invoke-virtual {v0, v1, v2}, Landroid/content/pm/PackageManager;->getPackageInfo(Ljava/lang/String;I)Landroid/content/pm/PackageInfo;
                            move-result-object v0
                            iget-wide v1, v0, Landroid/content/pm/PackageInfo;->firstInstallTime:J
                            sput-wide v1, $tokenClass->$GMS_INSTALL_TIME_FIELD:J
                            :try_end
                            .catch Ljava/lang/Exception; {:try_start .. :try_end} :catch
                            :catch
                            return-void
                        """.trimIndent(),
                    )
                }

                if (tokenClassDef.methods.none { it.name == GET_PUSH_TOKEN_VERSION_METHOD }) {
                    tokenClassDef.addMethod(
                        name = GET_PUSH_TOKEN_VERSION_METHOD,
                        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
                        returnType = "Ljava/lang/String;",
                        parameters = listOf("Ljava/lang/String;"),
                        smali = """
                            sget-wide v0, $tokenClass->$GMS_INSTALL_TIME_FIELD:J
                            const-wide/16 v2, 0x0
                            cmp-long v4, v0, v2
                            if-eqz v4, :fallback
                            new-instance v2, Ljava/lang/StringBuilder;
                            invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V
                            invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                            move-result-object v2
                            const-string v3, ":"
                            invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
                            move-result-object v2
                            invoke-virtual {v2, v0, v1}, Ljava/lang/StringBuilder;->append(J)Ljava/lang/StringBuilder;
                            move-result-object v2
                            invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
                            move-result-object v2
                            return-object v2
                            :fallback
                            return-object p0
                        """.trimIndent(),
                    )
                }

                if (tokenClassDef.methods.none { it.name == IS_PUSH_TOKEN_VERSION_CURRENT_METHOD }) {
                    tokenClassDef.addMethod(
                        name = IS_PUSH_TOKEN_VERSION_CURRENT_METHOD,
                        accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
                        returnType = "Z",
                        parameters = listOf("Ljava/lang/String;", "Ljava/lang/String;"),
                        smali = """
                            if-eqz p1, :false
                            invoke-static { p0 }, $tokenClass->$GET_PUSH_TOKEN_VERSION_METHOD(Ljava/lang/String;)Ljava/lang/String;
                            move-result-object v0
                            invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                            move-result v0
                            return v0
                            :false
                            const/4 v0, 0x0
                            return v0
                        """.trimIndent(),
                    )
                }
            }

            saveMatch?.let { match ->
                val putVersion = match.instructionMatches[1]
                val versionRegister = putVersion.instruction.registersUsed[2]
                match.method.addInstructions(
                    putVersion.index,
                    """
                        invoke-static { v$versionRegister }, $tokenClass->$GET_PUSH_TOKEN_VERSION_METHOD(Ljava/lang/String;)Ljava/lang/String;
                        move-result-object v$versionRegister
                    """.trimIndent(),
                )
            }

            FirebaseTokenVersionCheckFingerprint(tokenClass).matchAllOrNull()?.forEach { match ->
                val compareVersion = match.instructionMatches.last()
                val (appVersionRegister, cachedVersionRegister) = compareVersion.instruction.registersUsed
                match.method.replaceInstruction(
                    compareVersion.index,
                    "invoke-static { v$appVersionRegister, v$cachedVersionRegister }, " +
                        "$tokenClass->$IS_PUSH_TOKEN_VERSION_CURRENT_METHOD(Ljava/lang/String;Ljava/lang/String;)Z",
                )

                val originalMethod = match.originalMethod
                val isStatic = AccessFlags.STATIC.isSet(originalMethod.accessFlags)
                val classDef = match.originalClassDef
                val contextField = classDef.fields.firstOrNull {
                    it.type == "Landroid/content/Context;" &&
                        AccessFlags.STATIC.isSet(it.accessFlags) == isStatic
                }
                if (contextField != null) {
                    val getContext = if (isStatic) {
                        "sget-object t0, ${classDef.type}->${contextField.name}:Landroid/content/Context;"
                    } else {
                        "iget-object t0, p0, ${classDef.type}->${contextField.name}:Landroid/content/Context;"
                    }
                    match.method.addInstructions(
                        0,
                        """
                            $getContext
                            invoke-static { t0 }, $tokenClass->$INIT_PUSH_TOKEN_VERSION_METHOD(Landroid/content/Context;)V
                        """.trimIndent(),
                    )
                }
            }
        }

        resourceXml("AndroidManifest.xml").use { manifest ->
            // The push receiver's permission and action, and the app's own uses-permission.
            // microG only sends to receivers that are protected by its own permission.
            manifest.elements().forEach { element ->
                element.attributeNames.forEach attributed@{ name ->
                    val value = element.attribute(name) ?: return@attributed
                    if (!value.contains("com.google.android.c2dm")) return@attributed
                    element.setAttribute(name, value.toMicroG())
                }
            }

            // Android 11+ only lets the app see and bind to microG if it declares it.
            val queries = manifest.elements("queries").firstOrNull()
                ?: manifest.root.insertChild(0, "queries")
            if (queries.elements("package").none { it.attribute("android:name") == MICROG_PACKAGE_NAME }) {
                queries.appendChild("package") { setAttribute("android:name", MICROG_PACKAGE_NAME) }
            }

            // Read by microG, so Google sees the original package name and certificate
            // instead of the re-signed app.
            val application = manifest.elements("application").firstOrNull()
                ?: throw PatchException("The APK has no application element.")

            fun hasMetadata(name: String) =
                application.elements("meta-data").any { it.attribute("android:name") == name }

            val spoofedPackageName = "$MICROG_PACKAGE_NAME.SPOOFED_PACKAGE_NAME"
            if (!hasMetadata(spoofedPackageName)) {
                application.appendChild("meta-data") {
                    setAttribute("android:name", spoofedPackageName)
                    setAttribute("android:value", packageMetadata.packageName)
                }
            }

            val signatureSha1 = originalSignatureSha1()
            val spoofedSignature = "$MICROG_PACKAGE_NAME.SPOOFED_PACKAGE_SIGNATURE"
            if (signatureSha1 != null && !hasMetadata(spoofedSignature)) {
                application.appendChild("meta-data") {
                    setAttribute("android:name", spoofedSignature)
                    setAttribute("android:value", signatureSha1)
                }
            }
        }
    }
}
