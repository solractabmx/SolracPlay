package com.solractabmx.solracplay.sources

import kotlinx.serialization.Serializable

@Serializable
enum class SourceKind { IPTV_PLAYLIST, OPEN_MEDIA_CATALOG, GOVERNMENT_MEDIA, USER_LIBRARY }

@Serializable
enum class RightsStatus { VERIFIED_PUBLIC_DOMAIN, VERIFIED_OPEN_LICENSE, AUTHORIZED_PROVIDER, REVIEW_REQUIRED, REJECTED }

@Serializable
data class SourceDescriptor(
    val id: String,
    val name: String,
    val kind: SourceKind,
    val homepage: String,
    val catalogUrl: String? = null,
    val description: String,
    val enabled: Boolean = false,
    val requiresItemLevelRightsReview: Boolean = true
)

@Serializable
data class LicenseRecord(
    val rightsStatus: RightsStatus,
    val licenseName: String,
    val licenseUrl: String? = null,
    val attribution: String? = null,
    val commercialUseAllowed: Boolean = false,
    val modificationAllowed: Boolean = false,
    val territoryNotes: String? = null,
    val reviewedAt: String? = null,
    val reviewer: String? = null
)

@Serializable
data class UnifiedMediaRecord(
    val id: String,
    val sourceId: String,
    val sourceItemId: String,
    val title: String,
    val mediaType: String,
    val description: String = "",
    val language: String? = null,
    val country: String? = null,
    val posterUrl: String? = null,
    val playbackUrl: String? = null,
    val mimeType: String? = null,
    val license: LicenseRecord,
    val playable: Boolean = false
)

/**
 * Every provider adapter maps provider-specific records into the same model.
 * Implementations must preserve the original item URL and rights metadata.
 */
interface SourceAdapter {
    val descriptor: SourceDescriptor
    suspend fun search(query: String, language: String? = null): List<UnifiedMediaRecord>
}
