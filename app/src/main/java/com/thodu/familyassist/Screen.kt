package com.thodu.familyassist

import com.thodu.familyassist.data.PayDraft

/** Every screen of the app. Navigation is a simple state machine kept in [AppViewModel]. */
sealed interface Screen {
    data object Loading : Screen
    data class FamilySetup(val isFirstRun: Boolean = false, val fromSettings: Boolean = false) : Screen

    data object ParentHome : Screen
    data object ParentScan : Screen
    data class ParentAmount(val draft: PayDraft) : Screen
    data class ParentSharePay(val draft: PayDraft, val amount: String?, val fromAmount: Boolean = false) : Screen
    data object ParentCab : Screen

    // Feature 1: Send any photo (medicine, bill, screen)
    data object ParentAskPhoto : Screen
    data class ParentSharePhoto(val photoPath: String, val initialNote: String = "") : Screen

    // Feature 2: Share My Location
    data object ParentLocation : Screen

    // Feature 3: SOS / Urgent Help
    data object ParentSos : Screen

    // Settings (Language)
    data class Settings(val returnToFamilySetup: Boolean = false) : Screen
}
