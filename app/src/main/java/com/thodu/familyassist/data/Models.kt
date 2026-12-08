package com.thodu.familyassist.data

/** A saved family member who can receive WhatsApp requests and calls. */
data class FamilyMember(
    val id: String,
    val name: String,
    val phone: String,
    val photoPath: String? = null,
)

/** A shop QR or photo ready to share to WhatsApp. */
data class PayDraft(
    val rawUri: String = "",
    val vpa: String = "",
    val name: String = "",
    val amount: String? = null,
    val note: String = "",
    val photoPath: String? = null,
)

/** Controls which buttons are visible on the Home screen. */
data class HomeConfig(
    val showPay: Boolean = true,
    val showCab: Boolean = true,
    val showAskPhoto: Boolean = true,
    val showLocation: Boolean = true,
    val showSos: Boolean = true,
    val showWhatsAppCall: Boolean = true,
    val showCall: Boolean = true,
    val showBackupCall: Boolean = true,
)
