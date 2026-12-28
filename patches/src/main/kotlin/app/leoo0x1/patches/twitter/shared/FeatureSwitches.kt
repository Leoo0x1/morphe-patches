package app.leoo0x1.patches.twitter.shared

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourceFile

private const val FEATURE_SWITCH_MANIFEST = "res/raw/feature_switch_manifest"

internal data class SwitchValue(
    val key: String,
    val from: String,
    val to: String,
)

/** Disables boolean feature-switch defaults in the local feature-switch manifest. */
internal fun disableFeatureSwitches(vararg keys: String) = patchFeatureSwitchValues(
    *keys.map { SwitchValue(it, "true", "false") }.toTypedArray()
)

/** Rewrites feature-switch defaults in the local feature-switch manifest. */
internal fun patchFeatureSwitchValues(vararg values: SwitchValue) {
    val file = resourceFile(FEATURE_SWITCH_MANIFEST)
    var text = file.readText()

    values.forEach { switch ->
        val pattern = Regex(
            "(\"${Regex.escape(switch.key)}\"\\s*:\\s*\\{\\s*\"value\"\\s*:\\s*)${Regex.escape(switch.from)}(?=\\s*[},])"
        )
        val match = pattern.find(text)
            ?: throw PatchException(
                "Feature switch \"${switch.key}\" with value ${switch.from} was not found."
            )
        text = text.replaceRange(match.range, match.groupValues[1] + switch.to)
    }

    file.writeText(text)
}
