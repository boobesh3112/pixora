package com.pixora.app.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class BusinessProfile(
    val ownerName: String = "",
    val businessName: String = "",
    val profilePhotoPath: String? = null,
    val businessLogoPath: String? = null,
) {
    val hasCustomInfo: Boolean
        get() = ownerName.isNotBlank() || businessName.isNotBlank() ||
            !profilePhotoPath.isNullOrBlank() || !businessLogoPath.isNullOrBlank()

    val firstName: String
        get() = ownerName.trim().substringBefore(" ").ifBlank { "" }
}
