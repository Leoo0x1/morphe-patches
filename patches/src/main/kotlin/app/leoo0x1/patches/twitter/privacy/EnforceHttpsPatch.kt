package app.leoo0x1.patches.twitter.privacy

import app.leoo0x1.patches.twitter.shared.Constants.COMPATIBILITY_TWITTER
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.resourceXml

private const val NETWORK_SECURITY_CONFIG = """<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <!-- X's API/CDN traffic and all third-party endpoints are HTTPS-only. -->
    <base-config cleartextTrafficPermitted="false">
        <trust-anchors>
            <certificates src="system" />
        </trust-anchors>
    </base-config>
</network-security-config>
"""

/**
 * The manifest ships `android:usesCleartextTraffic="true"` and has no network security
 * config. All API and CDN traffic is HTTPS; X's own pinned trust store in
 * `res/raw/cacerts` covers api.x.com/twitter.com hosts.
 *
 * The manifest is switched to cleartext denied and linked to a new network security config
 * that uses the system CA store and blocks cleartext for every other host as well.
 */
@Suppress("unused")
val enforceHttpsPatch = patch(
    name = "Enforce HTTPS",
    description = "Turns off cleartext traffic and adds a network security config that only " +
        "trusts system CAs and denies cleartext for all hosts, closing any accidental " +
        "http:// fallback. X's pinned HTTPS API and CDN traffic is not affected."
) {
    compatibleWith(COMPATIBILITY_TWITTER)

    execute {
        // The stock APK has no res/xml/network_security_config.xml; the patcher generates
        // the resource ID for the new file.
        val configFile = resourceFile("res/xml/network_security_config.xml")
        configFile.parentFile?.mkdirs()
        configFile.writeText(NETWORK_SECURITY_CONFIG)

        resourceXml("AndroidManifest.xml").use { manifest ->
            val application = manifest.elements("application").firstOrNull()
                ?: throw PatchException("The APK has no application element.")

            application.setAttribute("android:usesCleartextTraffic", "false")
            application.setAttribute(
                "android:networkSecurityConfig",
                "@xml/network_security_config"
            )
        }
    }
}
