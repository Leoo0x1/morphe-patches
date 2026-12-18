package app.leoo0x1.patches.twitter.shared

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.xml.ResourceXml

/**
 * Removes the contiguous run of `<queries><package>` entries from [startName] through
 * [endName] inclusive. Throws if either boundary is missing or out of order, so a different
 * manifest layout cannot silently drop the wrong entries.
 */
internal fun ResourceXml.removePackageQueryRange(startName: String, endName: String) {
    val queries = elements("queries").firstOrNull()
        ?: throw PatchException("The manifest has no <queries> element.")

    val packages = queries.children("package")
    val startIndex = packages.indexOfFirst { it.attribute("android:name") == startName }
    val endIndex = packages.indexOfFirst { it.attribute("android:name") == endName }
    if (startIndex < 0 || endIndex < startIndex) {
        throw PatchException(
            "The <queries> package range $startName..$endName was not found."
        )
    }

    packages.subList(startIndex, endIndex + 1).forEach { it.remove() }
}
