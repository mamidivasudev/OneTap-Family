package com.thodu.familyassist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.thodu.familyassist.data.FamilyMember
import com.thodu.familyassist.data.HomeConfig
import com.thodu.familyassist.data.PayDraft
import com.thodu.familyassist.data.Prefs
import com.thodu.familyassist.util.AmountInput
import com.thodu.familyassist.util.UpiParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = Prefs(application)

    private val _screen = MutableStateFlow<Screen>(Screen.Loading)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _members = MutableStateFlow(prefs.members)
    val members: StateFlow<List<FamilyMember>> = _members.asStateFlow()

    private val _focusId = MutableStateFlow(prefs.focusMember()?.id.orEmpty())
    val focusId: StateFlow<String> = _focusId.asStateFlow()

    private val _parentName = MutableStateFlow(prefs.parentName)
    val parentName: StateFlow<String> = _parentName.asStateFlow()

    private val _language = MutableStateFlow(prefs.language)
    val language: StateFlow<String> = _language.asStateFlow()

    private val _homeConfig = MutableStateFlow(prefs.homeConfig)
    val homeConfig: StateFlow<HomeConfig> = _homeConfig.asStateFlow()

    private val _savedDestinations = MutableStateFlow(prefs.savedDestinations)
    val savedDestinations: StateFlow<List<String>> = _savedDestinations.asStateFlow()

    private val _voiceGuidance = MutableStateFlow(prefs.voiceGuidance)
    val voiceGuidance: StateFlow<Boolean> = _voiceGuidance.asStateFlow()

    private val _presetLocations = MutableStateFlow(prefs.presetLocations)
    val presetLocations: StateFlow<Map<String, String>> = _presetLocations.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        routeHome()
    }

    fun focusMember(): FamilyMember? {
        val list = _members.value
        return list.firstOrNull { it.id == _focusId.value } ?: list.firstOrNull()
    }

    fun backupMember(): FamilyMember? {
        val focus = focusMember() ?: return null
        return _members.value.firstOrNull { it.id != focus.id }
    }

    // ---------- navigation ----------

    fun routeHome() {
        val list = prefs.members
        _members.value = list
        _focusId.value = prefs.focusMember()?.id.orEmpty()
        _parentName.value = prefs.parentName
        _screen.value = if (list.isEmpty()) {
            Screen.FamilySetup(isFirstRun = true)
        } else {
            Screen.ParentHome
        }
    }

    fun go(screen: Screen) {
        _screen.value = screen
    }

    fun openFamily(fromSettings: Boolean = false) {
        _screen.value = Screen.FamilySetup(isFirstRun = _members.value.isEmpty(), fromSettings = fromSettings)
    }

    fun canGoBack(s: Screen): Boolean =
        s != Screen.Loading && s != Screen.ParentHome && !(s is Screen.FamilySetup && s.isFirstRun)

    fun back() {
        _screen.value = when (val s = _screen.value) {
            is Screen.FamilySetup -> when {
                s.isFirstRun -> s
                s.fromSettings -> Screen.Settings()
                else -> Screen.ParentHome
            }
            Screen.ParentScan,
            Screen.ParentCab,
            Screen.ParentAskPhoto,
            Screen.ParentLocation,
            Screen.ParentSos,
            -> Screen.ParentHome
            is Screen.Settings -> if (s.returnToFamilySetup) {
                Screen.FamilySetup(isFirstRun = _members.value.isEmpty())
            } else {
                Screen.ParentHome
            }
            is Screen.ParentAmount -> Screen.ParentScan
            is Screen.ParentSharePay -> if (s.fromAmount) Screen.ParentAmount(s.draft) else Screen.ParentScan
            is Screen.ParentSharePhoto -> Screen.ParentAskPhoto
            else -> s
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun setLanguage(code: String) {
        prefs.language = code
        _language.value = code
    }

    fun updateHomeConfig(transform: (HomeConfig) -> HomeConfig) {
        val next = transform(_homeConfig.value)
        prefs.homeConfig = next
        _homeConfig.value = next
    }

    fun setVoiceGuidance(enabled: Boolean) {
        prefs.voiceGuidance = enabled
        _voiceGuidance.value = enabled
    }

    fun addDestination(place: String) {
        val clean = place.trim()
        if (clean.isBlank()) return
        val updated = (listOf(clean) + _savedDestinations.value.filterNot { it.equals(clean, ignoreCase = true) }).take(12)
        prefs.savedDestinations = updated
        _savedDestinations.value = updated
    }

    fun removeDestination(place: String) {
        val updated = _savedDestinations.value.filterNot { it.equals(place, ignoreCase = true) }
        prefs.savedDestinations = updated
        _savedDestinations.value = updated
    }

    fun setPresetLocation(key: String, address: String) {
        val next = _presetLocations.value.toMutableMap()
        val clean = address.trim()
        if (clean.isBlank()) next.remove(key) else next[key] = clean
        prefs.presetLocations = next
        _presetLocations.value = next
    }

    // ---------- family contacts ----------

    fun setParentName(name: String) {
        prefs.parentName = name.trim()
        _parentName.value = prefs.parentName
    }

    fun addMember(name: String, phone: String, photoPath: String? = null, makeFocus: Boolean = true) {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        if (cleanName.isBlank() || cleanPhone.count { it.isDigit() } < 10) return

        val member = FamilyMember(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            phone = cleanPhone,
            photoPath = photoPath,
        )
        val updated = _members.value + member
        prefs.members = updated
        _members.value = updated

        if (makeFocus || _focusId.value.isBlank()) {
            prefs.focusId = member.id
            _focusId.value = member.id
        }
    }

    fun updateMemberPhoto(id: String, photoPath: String?) {
        val updated = _members.value.map { if (it.id == id) it.copy(photoPath = photoPath) else it }
        prefs.members = updated
        _members.value = updated
    }

    fun setFocus(id: String) {
        if (_members.value.none { it.id == id }) return
        prefs.focusId = id
        _focusId.value = id
    }

    fun deleteMember(id: String) {
        val updated = _members.value.filterNot { it.id == id }
        prefs.members = updated
        _members.value = updated

        if (_focusId.value == id || _focusId.value.isBlank()) {
            val nextFocus = updated.firstOrNull()?.id.orEmpty()
            prefs.focusId = nextFocus
            _focusId.value = nextFocus
        }
        if (updated.isEmpty()) {
            _screen.value = Screen.FamilySetup(isFirstRun = true)
        }
    }

    // ---------- pay: scan or photo -> optional amount -> WhatsApp share ----------

    fun onQrOrPhotoCaptured(rawQr: String?, photoPath: String?) {
        val parsed = rawQr?.let { UpiParser.parse(it) }
        if (parsed != null) {
            val draft = PayDraft(
                rawUri = rawQr,
                vpa = parsed.vpa,
                name = parsed.name,
                amount = parsed.amount,
                note = parsed.note,
                photoPath = photoPath,
            )
            _screen.value = if (parsed.amount != null) {
                Screen.ParentSharePay(draft, parsed.amount, fromAmount = false)
            } else {
                Screen.ParentAmount(draft)
            }
        } else if (photoPath != null) {
            val draft = PayDraft(photoPath = photoPath)
            _screen.value = Screen.ParentSharePay(draft, amount = null, fromAmount = false)
        } else {
            _error.value = getApplication<Application>().getString(R.string.scan_not_upi)
        }
    }

    fun onAmountEntered(draft: PayDraft, rawAmount: String) {
        val amount = AmountInput.normalizeOrNull(rawAmount) ?: return
        _screen.value = Screen.ParentSharePay(draft, amount, fromAmount = true)
    }

    fun onSkipAmount(draft: PayDraft) {
        _screen.value = Screen.ParentSharePay(draft, amount = null, fromAmount = true)
    }
}
