package com.thodu.familyassist.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thodu.familyassist.AppViewModel
import com.thodu.familyassist.R
import com.thodu.familyassist.Screen
import com.thodu.familyassist.util.VoiceGuide

@Composable
fun AppRoot(vm: AppViewModel) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val members by vm.members.collectAsStateWithLifecycle()
    val focusId by vm.focusId.collectAsStateWithLifecycle()
    val parentName by vm.parentName.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val homeConfig by vm.homeConfig.collectAsStateWithLifecycle()
    val savedDestinations by vm.savedDestinations.collectAsStateWithLifecycle()
    val presetLocations by vm.presetLocations.collectAsStateWithLifecycle()
    val voiceGuidance by vm.voiceGuidance.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    val focusMember = members.firstOrNull { it.id == focusId } ?: members.firstOrNull()
    val backupMember = focusMember?.let { f -> members.firstOrNull { it.id != f.id } }

    BackHandler(enabled = vm.canGoBack(screen)) { vm.back() }

    // Spoken instructions whenever a screen opens (respects the Voice guidance setting)
    val focusName = focusMember?.name ?: stringResource(R.string.family_fallback)
    val voiceText: String? = when (screen) {
        Screen.ParentHome -> if (focusMember != null) stringResource(R.string.voice_home_intro, focusName) else null
        is Screen.FamilySetup -> stringResource(R.string.voice_family)
        is Screen.Settings -> stringResource(R.string.voice_settings)
        Screen.ParentScan -> stringResource(R.string.voice_scan)
        is Screen.ParentAmount -> stringResource(R.string.voice_amount)
        is Screen.ParentSharePay -> stringResource(R.string.voice_share_pay, focusName)
        Screen.ParentCab -> stringResource(R.string.voice_cab, focusName)
        Screen.ParentAskPhoto -> stringResource(R.string.voice_ask_photo)
        is Screen.ParentSharePhoto -> stringResource(R.string.voice_share_photo, focusName)
        Screen.ParentLocation -> stringResource(R.string.voice_location, focusName)
        Screen.ParentSos -> stringResource(R.string.voice_sos, focusName)
        else -> null
    }
    val appContext = LocalContext.current
    LaunchedEffect(screen) {
        if (voiceText != null) VoiceGuide.speak(appContext, voiceText) else VoiceGuide.stop()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (val s = screen) {
            Screen.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            is Screen.FamilySetup -> FamilyScreen(
                isFirstRun = s.isFirstRun,
                parentName = parentName,
                members = members,
                focusId = focusMember?.id.orEmpty(),
                onSaveParentName = { vm.setParentName(it) },
                onAddMember = { name, phone, photo, makeFocus -> vm.addMember(name, phone, photo, makeFocus) },
                onUpdatePhoto = { id, photo -> vm.updateMemberPhoto(id, photo) },
                onSetFocus = { vm.setFocus(it) },
                onDeleteMember = { vm.deleteMember(it) },
                onOpenSettings = { vm.go(Screen.Settings(returnToFamilySetup = true)) },
                onDone = { vm.routeHome() },
                onBack = { vm.back() },
            )

            Screen.ParentHome -> ParentHomeScreen(
                parentName = parentName,
                focusMember = focusMember,
                backupMember = backupMember,
                homeConfig = homeConfig,
                onPay = { vm.go(Screen.ParentScan) },
                onCab = { vm.go(Screen.ParentCab) },
                onAskPhoto = { vm.go(Screen.ParentAskPhoto) },
                onLocation = { vm.go(Screen.ParentLocation) },
                onSos = { vm.go(Screen.ParentSos) },
                onOpenFamily = { vm.openFamily(fromSettings = false) },
                onOpenSettings = { vm.go(Screen.Settings(returnToFamilySetup = false)) },
            )

            Screen.ParentScan -> ScanScreen(
                onCaptured = { rawQr, photoPath -> vm.onQrOrPhotoCaptured(rawQr, photoPath) },
                onBack = { vm.back() },
            )

            is Screen.ParentAmount -> AmountScreen(
                draft = s.draft,
                onNext = { vm.onAmountEntered(s.draft, it) },
                onSkip = { vm.onSkipAmount(s.draft) },
                onBack = { vm.back() },
            )

            is Screen.ParentSharePay -> SharePayScreen(
                draft = s.draft,
                amount = s.amount,
                focusMember = focusMember,
                onDone = { vm.routeHome() },
                onBack = { vm.back() },
            )

            Screen.ParentCab -> CabScreen(
                focusMember = focusMember,
                savedDestinations = savedDestinations,
                presetLocations = presetLocations,
                onSavePresetLocation = { k, addr -> vm.setPresetLocation(k, addr) },
                onSaveDestination = { vm.addDestination(it) },
                onRemoveDestination = { vm.removeDestination(it) },
                onDone = { vm.routeHome() },
                onBack = { vm.back() },
            )

            Screen.ParentAskPhoto -> AskPhotoScreen(
                focusMember = focusMember,
                onCaptured = { path, note -> vm.go(Screen.ParentSharePhoto(path, note)) },
                onBack = { vm.back() },
            )

            is Screen.ParentSharePhoto -> SharePhotoScreen(
                photoPath = s.photoPath,
                initialNote = s.initialNote,
                focusMember = focusMember,
                onDone = { vm.routeHome() },
                onBack = { vm.back() },
            )

            Screen.ParentLocation -> LocationScreen(
                focusMember = focusMember,
                onDone = { vm.routeHome() },
                onBack = { vm.back() },
            )

            Screen.ParentSos -> SosScreen(
                focusMember = focusMember,
                backupMember = backupMember,
                onBack = { vm.back() },
            )

            is Screen.Settings -> SettingsScreen(
                currentLang = language,
                homeConfig = homeConfig,
                voiceGuidance = voiceGuidance,
                onSelectLanguage = { vm.setLanguage(it) },
                onUpdateHomeConfig = { vm.updateHomeConfig(it) },
                onSetVoiceGuidance = { vm.setVoiceGuidance(it) },
                onOpenFamily = { vm.openFamily(fromSettings = true) },
                onBack = { vm.back() },
            )
        }

        error?.let { message ->
            ErrorBanner(
                message = message,
                onDismiss = { vm.clearError() },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
