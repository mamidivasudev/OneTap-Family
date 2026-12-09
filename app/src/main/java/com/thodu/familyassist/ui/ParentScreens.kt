package com.thodu.familyassist.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.thodu.familyassist.R
import com.thodu.familyassist.data.FamilyMember
import com.thodu.familyassist.data.HomeConfig
import com.thodu.familyassist.data.PayDraft
import com.thodu.familyassist.util.AmountInput
import com.thodu.familyassist.util.VoiceGuide
import com.thodu.familyassist.util.buildPayMessage
import com.thodu.familyassist.util.placeCall
import com.thodu.familyassist.util.shareToWhatsApp
import com.thodu.familyassist.util.startWhatsAppVideoCall
import java.io.File
import java.util.Locale

/** Returns a function that phones [phone] directly (asks for the call permission the first time). */
@Composable
fun rememberCaller(phone: String): () -> Unit {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        placeCall(context, phone, direct = granted)
    }
    return remember(phone) {
        val action: () -> Unit = {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.CALL_PHONE
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                placeCall(context, phone, direct = true)
            } else {
                permissionLauncher.launch(Manifest.permission.CALL_PHONE)
            }
        }
        action
    }
}

/** Opens the Focus contact's WhatsApp chat directly so the user can tap Video Call. */
@Composable
fun rememberWhatsAppVideoCaller(phone: String): () -> Unit {
    val context = LocalContext.current
    return remember(phone) {
        { startWhatsAppVideoCall(context, phone) }
    }
}

// ---------------------------------------------------------------------------------------------
// Home: Focus family badge + three giant buttons
// ---------------------------------------------------------------------------------------------

@Composable
fun ParentHomeScreen(
    parentName: String,
    focusMember: FamilyMember?,
    backupMember: FamilyMember?,
    homeConfig: HomeConfig,
    onPay: () -> Unit,
    onCab: () -> Unit,
    onAskPhoto: () -> Unit,
    onLocation: () -> Unit,
    onSos: () -> Unit,
    onOpenFamily: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val focusName = focusMember?.name ?: stringResource(R.string.family_fallback)
    val callFocus = rememberCaller(focusMember?.phone.orEmpty())
    val videoCallFocus = rememberWhatsAppVideoCaller(focusMember?.phone.orEmpty())
    val callBackup = rememberCaller(backupMember?.phone.orEmpty())
    val context = LocalContext.current
    val showEnSub = remember { Locale.getDefault().language != "en" }
    val voiceIntro = stringResource(R.string.voice_home_intro, focusName)

    Column(
        Modifier
            .fillMaxSize()
            .background(ThoduBg)
            .verticalScroll(rememberScrollState()),
    ) {
        // Curved Emerald Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.78f)
                    quadraticBezierTo(w * 0.72f, h * 1.05f, w * 0.45f, h * 0.88f)
                    quadraticBezierTo(w * 0.20f, h * 0.72f, 0f, h * 0.92f)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(listOf(ThoduGreenDark, ThoduGreen)),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (parentName.isNotBlank()) {
                            "🙏 " + stringResource(R.string.greeting, parentName)
                        } else {
                            "🙏 " + stringResource(R.string.greeting_simple)
                        },
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFFFD54F)),
                    )
                }

                // Voice guidance speaker button
                Surface(
                    onClick = { VoiceGuide.speak(context, voiceIntro, force = true) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.voice_guide_btn),
                            tint = ThoduGreenDark,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))

                // White Family card button
                Surface(
                    onClick = onOpenFamily,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Filled.Group,
                            contentDescription = null,
                            tint = ThoduGreen,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            stringResource(R.string.btn_family),
                            color = ThoduGreenDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                // White Settings square button
                Surface(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = Color(0xFF263238),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (homeConfig.showPay) {
                GradientActionPill(
                    title = stringResource(R.string.btn_pay),
                    subtitle = if (showEnSub) "(Pay)" else null,
                    topColor = Color(0xFF1A9D45),
                    bottomColor = ThoduGreenDark,
                    leading = {
                        Image(
                            painter = painterResource(R.drawable.ic_qr_scan),
                            contentDescription = null,
                            modifier = Modifier.size(38.dp),
                        )
                    },
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White,
                            modifier = Modifier
                                .size(38.dp)
                                .rotate(-8f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.QrCode2,
                                    contentDescription = null,
                                    tint = Color(0xFF1B2B21),
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    },
                    onClick = onPay,
                )
            }

            if (homeConfig.showCab) {
                GradientActionPill(
                    title = stringResource(R.string.btn_cab),
                    subtitle = if (showEnSub) "(Book Cab)" else null,
                    topColor = Color(0xFF1E7EE6),
                    bottomColor = ThoduBlueDark,
                    leading = {
                        Icon(
                            Icons.Filled.DirectionsCar,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp),
                        )
                    },
                    trailing = {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFFF6B6B),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    },
                    onClick = onCab,
                )
            }

            if (homeConfig.showAskPhoto || homeConfig.showLocation) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (homeConfig.showAskPhoto) {
                        GradientTilePill(
                            title = stringResource(R.string.btn_ask_photo),
                            subtitle = if (showEnSub) "(Send Photo)" else null,
                            topColor = ThoduTeal,
                            bottomColor = ThoduTealDark,
                            icon = Icons.Filled.CameraAlt,
                            modifier = Modifier.weight(1f),
                            onClick = onAskPhoto,
                        )
                    }
                    if (homeConfig.showLocation) {
                        GradientTilePill(
                            title = stringResource(R.string.btn_location),
                            subtitle = if (showEnSub) "(My Location)" else null,
                            topColor = ThoduPurple,
                            bottomColor = ThoduPurpleDark,
                            icon = Icons.Filled.LocationOn,
                            modifier = Modifier.weight(1f),
                            onClick = onLocation,
                        )
                    }
                }
            }

            if (homeConfig.showSos) {
                GradientActionPill(
                    title = stringResource(R.string.btn_sos),
                    subtitle = if (showEnSub) "(SOS Help)" else null,
                    topColor = ThoduRed,
                    bottomColor = ThoduRedDark,
                    leading = {
                        Image(
                            painter = painterResource(R.drawable.ic_sos_siren),
                            contentDescription = null,
                            modifier = Modifier.size(38.dp),
                        )
                    },
                    onClick = onSos,
                )
            }

            if (homeConfig.showWhatsAppCall) {
                GradientActionPill(
                    title = stringResource(R.string.btn_video_call, focusName),
                    subtitle = if (showEnSub) "(WhatsApp Call $focusName)" else null,
                    topColor = Color(0xFF23A64F),
                    bottomColor = Color(0xFF107834),
                    leading = {
                        Image(
                            painter = painterResource(R.drawable.ic_whatsapp),
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                        )
                    },
                    trailing = {
                        Icon(
                            Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    },
                    onClick = {
                        if (focusMember != null) videoCallFocus() else onOpenFamily()
                    },
                )
            }

            if (homeConfig.showCall) {
                GradientActionPill(
                    title = stringResource(R.string.btn_call, focusName),
                    subtitle = if (showEnSub) "(Call $focusName)" else null,
                    topColor = ThoduOrange,
                    bottomColor = ThoduOrangeDark,
                    leading = {
                        Icon(
                            Icons.Filled.Call,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    },
                    onClick = {
                        if (focusMember != null) callFocus() else onOpenFamily()
                    },
                )
            }

            if (homeConfig.showBackupCall && backupMember != null) {
                OutlinedButton(
                    onClick = callBackup,
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.backup_call, backupMember.name),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            val anyVisible = homeConfig.showPay || homeConfig.showCab || homeConfig.showAskPhoto ||
                homeConfig.showLocation || homeConfig.showSos || homeConfig.showWhatsAppCall ||
                homeConfig.showCall || (homeConfig.showBackupCall && backupMember != null)
            if (!anyVisible) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ThoduCard),
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            stringResource(R.string.home_empty_hint),
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                        )
                        BigButton(
                            text = stringResource(R.string.settings_title),
                            color = ThoduGreen,
                            icon = Icons.Filled.Settings,
                            fontSize = 22.sp,
                            onClick = onOpenSettings,
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Pay flow: optional amount keypad -> WhatsApp share preview
// ---------------------------------------------------------------------------------------------

@Composable
fun AmountScreen(
    draft: PayDraft,
    onNext: (String) -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val valid = AmountInput.normalizeOrNull(input) != null

    Column(
        Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(stringResource(R.string.amount_title), onBack)
        if (draft.name.isNotBlank()) {
            Text(draft.name, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(stringResource(R.string.amount_hint), fontSize = 16.sp, color = ThoduMuted)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ThoduCard),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                text = if (input.isEmpty()) "₹0" else "₹$input",
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "⌫"),
            ).forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    row.forEach { key ->
                        KeypadKey(
                            label = key,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            onClick = {
                                input = AmountInput.apply(input, key)
                            },
                        )
                    }
                }
            }
        }

        BigButton(
            text = stringResource(R.string.next),
            color = ThoduGreen,
            enabled = valid,
            onClick = { onNext(input) },
        )

        TextButton(
            onClick = onSkip,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(stringResource(R.string.skip_amount), fontSize = 18.sp)
        }
        GoBackButton(onClick = onBack)
    }
}

@Composable
private fun KeypadKey(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Text(label, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SharePayScreen(
    draft: PayDraft,
    amount: String?,
    focusMember: FamilyMember?,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val focusName = focusMember?.name ?: stringResource(R.string.family_fallback)
    val bitmap = remember(draft.photoPath) {
        draft.photoPath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(stringResource(R.string.share_pay_title), onBack)

        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(20.dp)),
            )
        }

        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ThoduCard),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (draft.name.isNotBlank()) {
                    Text(stringResource(R.string.to_shop), fontSize = 15.sp, color = ThoduMuted)
                    Text(draft.name, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                if (draft.vpa.isNotBlank()) {
                    Text(draft.vpa, fontSize = 16.sp, color = ThoduMuted)
                }
                if (!amount.isNullOrBlank()) {
                    Text("₹$amount", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = ThoduGreen)
                }
                if (draft.name.isBlank() && draft.vpa.isBlank()) {
                    Text(stringResource(R.string.photo_ready_hint), fontSize = 18.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        BigButton(
            text = stringResource(R.string.share_to_whatsapp, focusName),
            color = ThoduGreen,
            icon = Icons.Filled.Share,
            fontSize = 22.sp,
            onClick = {
                val msg = buildPayMessage(draft, amount)
                val file = draft.photoPath?.let { File(it) }
                shareToWhatsApp(
                    context = context,
                    phone = focusMember?.phone.orEmpty(),
                    message = msg,
                    imageFile = file,
                )
            },
        )

        OutlinedButton(
            onClick = onDone,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Text(stringResource(R.string.done), fontSize = 19.sp)
        }
        GoBackButton(onClick = onBack)
    }
}
