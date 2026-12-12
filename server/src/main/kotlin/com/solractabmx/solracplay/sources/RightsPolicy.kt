package com.solractabmx.solracplay.sources

object RightsPolicy {
    /**
     * Discovery is not authorization. Only records with an explicit reviewed
     * rights status may be exposed as playable.
     */
    fun canEnablePlayback(record: UnifiedMediaRecord): Boolean {
        val rights = record.license
        val approvedStatus = rights.rightsStatus in setOf(
            RightsStatus.VERIFIED_PUBLIC_DOMAIN,
            RightsStatus.VERIFIED_OPEN_LICENSE,
            RightsStatus.AUTHORIZED_PROVIDER
        )
        val hasHttpsStream = record.playbackUrl
            ?.let { runCatching { java.net.URI(it) }.getOrNull() }
            ?.let { it.scheme.equals("https", true) && !it.host.isNullOrBlank() }
            ?: false

        return approvedStatus && hasHttpsStream && !rights.licenseName.isBlank()
    }

    fun publishable(record: UnifiedMediaRecord): UnifiedMediaRecord =
        record.copy(playable = canEnablePlayback(record))
}
