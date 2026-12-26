package com.bedrocklauncher.runtime

import com.bedrocklauncher.model.CompatibilityCheckResult
import com.bedrocklauncher.model.InstalledVersion
import com.bedrocklauncher.model.MinecraftVersion
import com.bedrocklauncher.model.WorldRiskLevel

class CompatibilityChecker(
    private val deviceSdk: Int,
    private val deviceAbis: List<String>
) {
    fun evaluate(
        target: MinecraftVersion,
        currentlyInstalled: InstalledVersion?
    ): CompatibilityCheckResult {
        val warnings = mutableListOf<String>()
        val blocking = mutableListOf<String>()

        val sdkCompatible = deviceSdk >= target.compatibility.minSdk
        if (!sdkCompatible) {
            blocking.add("Requires Android API ${target.compatibility.minSdk}+ (this device runs API $deviceSdk).")
        }

        val abiCompatible = target.compatibility.supportedAbis.isEmpty() ||
            target.compatibility.supportedAbis.any { it in deviceAbis }
        if (!abiCompatible) {
            blocking.add(
                "Incompatible CPU architecture. Package supports ${target.compatibility.supportedAbis.joinToString()}, " +
                    "device supports ${deviceAbis.joinToString()}."
            )
        }

        val isDowngrade = currentlyInstalled != null && target.versionCode < currentlyInstalled.versionCode
        val isUpgrade = currentlyInstalled != null && target.versionCode > currentlyInstalled.versionCode

        val requiresUninstallFirst = isDowngrade
        val worldRiskLevel = when {
            isDowngrade -> {
                warnings.add(
                    "Downgrading from ${currentlyInstalled?.versionName} to ${target.versionName} is blocked by Android's package manager " +
                        "unless the newer version is uninstalled first."
                )
                warnings.add(
                    "Worlds opened in ${currentlyInstalled?.versionName} may fail to load or lose newer blocks/entities in ${target.versionName}. " +
                        "Create a world backup before proceeding."
                )
                WorldRiskLevel.HIGH
            }
            isUpgrade -> {
                warnings.add("Back up important worlds before upgrading so you can safely roll back later.")
                WorldRiskLevel.LOW
            }
            else -> WorldRiskLevel.NONE
        }

        return CompatibilityCheckResult(
            isCompatible = blocking.isEmpty(),
            isDowngrade = isDowngrade,
            isUpgrade = isUpgrade,
            sdkCompatible = sdkCompatible,
            abiCompatible = abiCompatible,
            requiresUninstallFirst = requiresUninstallFirst,
            worldRiskLevel = worldRiskLevel,
            warnings = warnings,
            blockingReasons = blocking
        )
    }
}
