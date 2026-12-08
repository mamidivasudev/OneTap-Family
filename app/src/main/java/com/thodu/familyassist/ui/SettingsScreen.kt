package com.thodu.familyassist.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thodu.familyassist.R
import com.thodu.familyassist.data.HomeConfig
import com.thodu.familyassist.util.LocaleHelper
import com.thodu.familyassist.util.VoiceGuide
import java.util.Locale

private enum class SettingsTab { HUB, LANGUAGE, HOME_BUTTONS }

private data class HomeToggleItem(
    val label: String,
    val enHint: String,
    val checked: Boolean,
    val icon: @Composable () -> Unit,
    val update: (Boolean) -> HomeConfig,
)

@Composable
fun SettingsScreen(
    currentLang: String,
    homeConfig: HomeConfig,
    voiceGuidance: Boolean,
    onSelectLanguage: (String) -> Unit,
    onUpdateHomeConfig: ((HomeConfig) -> HomeConfig) -> Unit,
    onSetVoiceGuidance: (Boolean) -> Unit,
    onOpenFamily: () -> Unit,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val activity = ctx as? Activity
    var tab by remember { mutableStateOf(SettingsTab.HUB) }
    val showEnSub = remember(currentLang) { Locale.getDefault().language != "en" }

    BackHandler(enabled = tab != SettingsTab.HUB) {
        tab = SettingsTab.HUB
    }

    val headerTitle = when (tab) {
        SettingsTab.HUB -> stringResource(R.string.settings_title)
        SettingsTab.LANGUAGE -> stringResource(R.string.language_title)
        SettingsTab.HOME_BUTTONS -> stringResource(R.string.home_config_title)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(ThoduBg),
    ) {
        // Static curved header (no top-left back arrow in Settings; Go Back is pinned at bottom)
        CurvedGreenHeader(
            title = headerTitle,
            icon = { Icon(Icons.Filled.Settings, null, tint = Color.White, modifier = Modifier.size(26.dp)) },
            onBack = null,
        )

        when (tab) {
            SettingsTab.HUB -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SettingsHubCard(
                            title = stringResource(R.string.language_title),
                            subtitle = null,
                            bgColor = Color(0xFFE6F5EC),
                            borderColor = Color(0xFFBBE3C8),
                            iconTint = ThoduGreen,
                            icon = Icons.Filled.Translate,
                            modifier = Modifier.weight(1f),
                            onClick = { tab = SettingsTab.LANGUAGE },
                        )
                        SettingsHubCard(
                            title = stringResource(R.string.home_config_title),
                            subtitle = stringResource(R.string.home_config_short_hint),
                            bgColor = Color(0xFFEFEAFF),
                            borderColor = Color(0xFFD2C4FF),
                            iconTint = Color(0xFF6A1B9A),
                            icon = Icons.Filled.Home,
                            modifier = Modifier.weight(1f),
                            onClick = { tab = SettingsTab.HOME_BUTTONS },
                        )
                    }

                    SettingsHubCard(
                        title = stringResource(R.string.manage_family_title),
                        subtitle = stringResource(R.string.manage_family_hint),
                        bgColor = Color(0xFFFFF4E0),
                        borderColor = Color(0xFFFFDBA3),
                        iconTint = ThoduOrange,
                        icon = Icons.Filled.Group,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenFamily,
                    )

                    Spacer(Modifier.height(4.dp))
                }
            }

            SettingsTab.LANGUAGE -> {
                val options = listOf(
                    Triple(LocaleHelper.TELUGU, "తెలుగు", "Telugu"),
                    Triple(LocaleHelper.ENGLISH, "English", "English"),
                    Triple(LocaleHelper.HINDI, "हिन्दी", "Hindi"),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    options.forEach { (code, nativeLabel, subLabel) ->
                        val selected = currentLang == code
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!selected) {
                                        onSelectLanguage(code)
                                        activity?.recreate()
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) Color(0xFFE8F5E9) else Color.White,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) ThoduGreen else Color(0xFFDDE5DF),
                            ),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (selected) ThoduGreen else ThoduMuted,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(nativeLabel, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    if (nativeLabel != subLabel) {
                                        Text(subLabel, fontSize = 13.sp, color = ThoduMuted)
                                    }
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ThoduCard),
                        border = BorderStroke(1.dp, Color(0xFFE3ECE6)),
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = !voiceGuidance
                                    onSetVoiceGuidance(next)
                                    if (next) VoiceGuide.speak(ctx, ctx.getString(R.string.voice_guide_title), force = true)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = ThoduGreen, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.voice_guide_title), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(R.string.voice_guide_hint), fontSize = 12.sp, color = ThoduMuted)
                            }
                            Switch(
                                checked = voiceGuidance,
                                onCheckedChange = { v ->
                                    onSetVoiceGuidance(v)
                                    if (v) VoiceGuide.speak(ctx, ctx.getString(R.string.voice_guide_title), force = true)
                                },
                                modifier = Modifier.scale(0.85f),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ThoduGreen,
                                ),
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                }
            }

            SettingsTab.HOME_BUTTONS -> {
                val homeItems = listOf(
                    HomeToggleItem(
                        label = stringResource(R.string.cfg_pay),
                        enHint = "(Pay - Scan QR)",
                        checked = homeConfig.showPay,
                        icon = { Icon(Icons.Filled.QrCodeScanner, null, tint = ThoduGreen, modifier = Modifier.size(24.dp)) },
                        update = { v -> homeConfig.copy(showPay = v) },
                    ),
                    HomeToggleItem(
                        label = stringResource(R.string.cfg_cab),
                        enHint = "(Book Cab)",
                        checked = homeConfig.showCab,
                        icon = { Icon(Icons.Filled.DirectionsCar, null, tint = ThoduBlue, modifier = Modifier.size(24.dp)) },
                        update = { v -> homeConfig.copy(showCab = v) },
                    ),
                    HomeToggleItem(
                        label = stringResource(R.string.cfg_ask_photo),
                        enHint = "(Send Photo)",
                        checked = homeConfig.showAskPhoto,
                        icon = { Icon(Icons.Filled.CameraAlt, null, tint = ThoduTeal, modifier = Modifier.size(24.dp)) },
                        update = { v -> homeConfig.copy(showAskPhoto = v) },
                    ),
                    HomeToggleItem(
                        label = stringResource(R.string.cfg_location),
                        enHint = "(My Location)",
                        checked = homeConfig.showLocation,
                        icon = { Icon(Icons.Filled.LocationOn, null, tint = ThoduPurple, modifier = Modifier.size(24.dp)) },
                        update = { v -> homeConfig.copy(showLocation = v) },
                    ),
                    HomeToggleItem(
                        label = stringResource(R.string.cfg_sos),
                        enHint = "(SOS Help)",
                        checked = homeConfig.showSos,
                        icon = { Image(painterResource(R.drawable.ic_sos_siren), null, modifier = Modifier.size(26.dp)) },
                        update = { v -> homeConfig.copy(showSos = v) },
                    ),
                    HomeToggleItem(
                        label = stringResource(R.string.cfg_whatsapp_call),
                        enHint = "(WhatsApp Call)",
                        checked = homeConfig.showWhatsAppCall,
                        icon = { Image(painterResource(R.drawable.ic_whatsapp), null, modifier = Modifier.size(24.dp)) },
                        update = { v -> homeConfig.copy(showWhatsAppCall = v) },
                    ),
                    HomeToggleItem(
                        label = stringResource(R.string.cfg_call),
                        enHint = "(Phone Call)",
                        checked = homeConfig.showCall,
                        icon = { Icon(Icons.Filled.Call, null, tint = ThoduOrange, modifier = Modifier.size(24.dp)) },
                        update = { v -> homeConfig.copy(showCall = v) },
                    ),
                    HomeToggleItem(
                        label = stringResource(R.string.cfg_backup_call),
                        enHint = "(Backup Contact Call)",
                        checked = homeConfig.showBackupCall,
                        icon = { Icon(Icons.Filled.Group, null, tint = ThoduBlue, modifier = Modifier.size(24.dp)) },
                        update = { v -> homeConfig.copy(showBackupCall = v) },
                    ),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ThoduCard),
                        border = BorderStroke(1.dp, Color(0xFFE3ECE6)),
                    ) {
                        Column(Modifier.padding(vertical = 4.dp)) {
                            homeItems.forEachIndexed { index, item ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onUpdateHomeConfig { item.update(!item.checked) } }
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(26.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        item.icon()
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.label,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (showEnSub) {
                                            Text(
                                                item.enHint,
                                                fontSize = 11.sp,
                                                color = ThoduMuted,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = item.checked,
                                        onCheckedChange = { v -> onUpdateHomeConfig { item.update(v) } },
                                        modifier = Modifier.scale(0.82f),
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = ThoduGreen,
                                        ),
                                    )
                                }
                                if (index < homeItems.lastIndex) {
                                    HorizontalDivider(color = Color(0xFFF3F3F3))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }

        // Pinned Go Back footer in one consistent place at the bottom of the screen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            GoBackButton(
                onClick = {
                    if (tab == SettingsTab.HUB) onBack() else tab = SettingsTab.HUB
                },
            )
        }
    }
}

@Composable
private fun SettingsHubCard(
    title: String,
    subtitle: String?,
    bgColor: Color,
    borderColor: Color,
    iconTint: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(172.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(44.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B2B21),
                        maxLines = 2,
                        lineHeight = 20.sp,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            subtitle,
                            fontSize = 12.sp,
                            color = Color(0xFF455A64),
                            maxLines = 2,
                            lineHeight = 15.sp,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFF37474F),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
