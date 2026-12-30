package com.chjulian.journal.core.config

data class JournalFeatureFlags(
    val cloudBackupEnabled: Boolean = false,
    val appVersionName: String = "1.0.0",
    val appVersionCode: Int = 1,
    val distributionFlavor: String = "public",
    val githubOwner: String = "ChJulian13",
    val githubRepo: String = "Journal",
)
