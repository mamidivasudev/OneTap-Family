package com.thodu.familyassist.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.speech.RecognizerIntent
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.thodu.familyassist.R
import com.thodu.familyassist.data.FamilyMember
import com.thodu.familyassist.util.Feedback
import com.thodu.familyassist.util.buildLocationMessage
import com.thodu.familyassist.util.buildPhotoHelpMessage
import com.thodu.familyassist.util.buildSosMessage
import com.thodu.familyassist.util.fetchBestLocation
import com.thodu.familyassist.util.speechIntent
import com.thodu.familyassist.util.getBatteryPercent
import com.thodu.familyassist.util.hasLocationPermission
import com.thodu.familyassist.util.saveShareBitmap
import com.thodu.familyassist.util.shareToWhatsApp
import com.thodu.familyassist.util.toast
import java.io.File

// ---------------------------------------------------------------------------------------------
// Feature 1: Send Any Photo ("Ask Family")
// ---------------------------------------------------------------------------------------------

@Composable
fun AskPhotoScreen(
    focusMember: FamilyMember?,
    onCaptured: (photoPath: String, initialNote: String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusName = focusMember?.name ?: stringResource(R.string.family_fallback)
    var selectedCategory by remember { mutableStateOf("") }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    val categories = listOf(
        Triple(stringResource(R.string.cat_medicine), Icons.Filled.Medication, ThoduOrange),
        Triple(stringResource(R.string.cat_bill), Icons.Filled.ReceiptLong, ThoduBlue),
        Triple(stringResource(R.string.cat_screen), Icons.Filled.PhoneAndroid, ThoduGreen),
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(ThoduBg),
    ) {
        CurvedGreenHeader(
            title = stringResource(R.string.ask_photo_title),
            icon = { Icon(Icons.Filled.CameraAlt, null, tint = Color.White, modifier = Modifier.size(28.dp)) },
            onBack = onBack,
        )

        if (!hasPermission) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                Text(stringResource(R.string.camera_needed), fontSize = 20.sp, textAlign = TextAlign.Center)
                BigButton(
                    text = stringResource(R.string.allow_camera),
                    color = ThoduGreen,
                    onClick = { launcher.launch(Manifest.permission.CAMERA) },
                )
                GoBackButton(onClick = onBack)
                Spacer(Modifier.weight(1f))
            }
            return
        }

        val previewView = remember { PreviewView(context) }

        DisposableEffect(lifecycleOwner) {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener(
                {
                    try {
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        provider.unbindAll()
                        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                    } catch (e: Exception) {
                        Log.e("Thodu", "Camera start failed", e)
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
            onDispose {
                try {
                    providerFuture.get().unbindAll()
                } catch (_: Exception) {
                }
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.ask_photo_to, focusName),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            // 3 Category chips: Medicine, Bill, Screen
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                categories.forEach { (label, icon, tint) ->
                    val selected = selectedCategory == label
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedCategory = if (selected) "" else label },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) Color(0xFFE8F5E9) else Color.White,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) ThoduGreen else Color(0xFFDDE5DF),
                        ),
                        shadowElevation = 2.dp,
                    ) {
                        Column(
                            Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(icon, null, tint = tint, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFE8F5E9),
                            ) {
                                Text(
                                    label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1B2B21),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Rounded viewfinder
            val shape = RoundedCornerShape(26.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .shadow(8.dp, shape)
                    .clip(shape)
                    .background(Color(0xFF141414))
                    .border(4.dp, Color.White, shape),
            ) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                CornerBracketOverlay(Modifier.fillMaxSize())
            }

            GradientActionPill(
                title = stringResource(R.string.take_photo),
                topColor = Color(0xFF1A9D45),
                bottomColor = ThoduGreenDark,
                leading = {
                    Icon(Icons.Filled.CameraAlt, null, tint = Color.White, modifier = Modifier.size(34.dp))
                },
                onClick = {
                    val bmp = previewView.bitmap
                    val path = bmp?.let { saveShareBitmap(context, it) }
                    if (path != null) {
                        Feedback.tap(context)
                        onCaptured(path, selectedCategory)
                    }
                },
            )
            GoBackButton(onClick = onBack)
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
fun SharePhotoScreen(
    photoPath: String,
    initialNote: String,
    focusMember: FamilyMember?,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val focusName = focusMember?.name ?: stringResource(R.string.family_fallback)
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    val bitmap = remember(photoPath) {
        runCatching { BitmapFactory.decodeFile(photoPath) }.getOrNull()
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) note = spoken
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(ThoduBg)
            .verticalScroll(rememberScrollState()),
    ) {
        CurvedGreenHeader(
            title = stringResource(R.string.share_pay_title),
            icon = { Image(painterResource(R.drawable.ic_whatsapp), null, modifier = Modifier.size(28.dp)) },
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(2.dp, Color.White, RoundedCornerShape(20.dp)),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(120) },
                    label = { Text(stringResource(R.string.photo_note_hint)) },
                    textStyle = TextStyle(fontSize = 18.sp),
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                FilledIconButton(
                    onClick = {
                        val intent = speechIntent(context, context.getString(R.string.photo_note_hint))
                        try {
                            speechLauncher.launch(intent)
                        } catch (_: ActivityNotFoundException) {
                            toast(context, R.string.no_speech)
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = ThoduGreen),
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = stringResource(R.string.cab_speak), tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }

            GradientActionPill(
                title = stringResource(R.string.share_to_whatsapp, focusName),
                topColor = Color(0xFF1A9D45),
                bottomColor = ThoduGreenDark,
                leading = {
                    Icon(Icons.Filled.Share, null, tint = Color.White, modifier = Modifier.size(32.dp))
                },
                onClick = {
                    shareToWhatsApp(
                        context = context,
                        phone = focusMember?.phone.orEmpty(),
                        message = buildPhotoHelpMessage(note),
                        imageFile = File(photoPath),
                    )
                },
            )

            OutlinedPillButton(text = stringResource(R.string.done), onClick = onDone)
            GoBackButton(onClick = onBack)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Feature 2: Share My Location (+ Battery %)
// ---------------------------------------------------------------------------------------------

@Composable
fun LocationScreen(
    focusMember: FamilyMember?,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val focusName = focusMember?.name ?: stringResource(R.string.family_fallback)
    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    var loading by remember { mutableStateOf(true) }
    var coords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    val battery = remember { getBatteryPercent(context) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        granted = res.values.any { it }
        if (!granted) loading = false
    }

    LaunchedEffect(Unit) {
        if (!granted) {
            launcher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    LaunchedEffect(granted) {
        if (granted) {
            loading = true
            val loc = fetchBestLocation(context)
            coords = loc?.let { it.latitude to it.longitude }
            loading = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(ThoduBg),
    ) {
        CurvedGreenHeader(
            title = stringResource(R.string.location_title),
            icon = { Icon(Icons.Filled.LocationOn, null, tint = Color.White, modifier = Modifier.size(28.dp)) },
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ThoduCard),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, Color(0xFFDCE8E0)),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFE6F5EC),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (loading) {
                                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp, color = ThoduGreen)
                                Text(stringResource(R.string.cab_pickup_loading), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            } else if (coords != null) {
                                Icon(Icons.Filled.CheckCircle, null, tint = ThoduGreen, modifier = Modifier.size(34.dp))
                                Text(stringResource(R.string.location_ready), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Filled.LocationOn, null, tint = ThoduMuted, modifier = Modifier.size(34.dp))
                                Text(stringResource(R.string.cab_pickup_failed), fontSize = 17.sp, color = ThoduMuted)
                            }
                        }
                    }

                    if (battery != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        ) {
                            Icon(Icons.Filled.BatteryStd, null, tint = ThoduGreen, modifier = Modifier.size(24.dp))
                            Text(stringResource(R.string.battery_label, battery), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    // Visual Location -> WhatsApp illustration row
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF3F8F5),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(vertical = 22.dp, horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFE3F2FD),
                                modifier = Modifier.size(74.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.LocationOn, null, tint = ThoduRed, modifier = Modifier.size(44.dp))
                                }
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = ThoduBlue,
                                modifier = Modifier.size(34.dp),
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFE8F5E9),
                                modifier = Modifier.size(74.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(painterResource(R.drawable.ic_whatsapp), null, modifier = Modifier.size(46.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            GradientActionPill(
                title = stringResource(R.string.share_to_whatsapp, focusName),
                topColor = Color(0xFF1A9D45),
                bottomColor = ThoduGreenDark,
                leading = {
                    Icon(Icons.Filled.Share, null, tint = Color.White, modifier = Modifier.size(32.dp))
                },
                onClick = {
                    shareToWhatsApp(
                        context = context,
                        phone = focusMember?.phone.orEmpty(),
                        message = buildLocationMessage(coords?.first, coords?.second, battery),
                    )
                },
            )

            OutlinedPillButton(text = stringResource(R.string.done), onClick = onDone)
            GoBackButton(onClick = onBack)
            Spacer(Modifier.height(6.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Feature 3: SOS / Urgent Help
// ---------------------------------------------------------------------------------------------

@Composable
fun SosScreen(
    focusMember: FamilyMember?,
    backupMember: FamilyMember?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val focusName = focusMember?.name ?: stringResource(R.string.family_fallback)
    val callFocus = rememberCaller(focusMember?.phone.orEmpty())
    val callBackup = rememberCaller(backupMember?.phone.orEmpty())
    var coords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    val battery = remember { getBatteryPercent(context) }
    var locGranted by remember { mutableStateOf(hasLocationPermission(context)) }
    val sosLocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> locGranted = result.values.any { it } }

    LaunchedEffect(Unit) {
        if (!locGranted) {
            sosLocLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }
    LaunchedEffect(locGranted) {
        if (locGranted) {
            val loc = fetchBestLocation(context)
            coords = loc?.let { it.latitude to it.longitude }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(ThoduBg),
    ) {
        CurvedGreenHeader(
            title = stringResource(R.string.sos_title),
            icon = { Image(painterResource(R.drawable.ic_sos_siren), null, modifier = Modifier.size(32.dp)) },
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFFEBEE),
                border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                shadowElevation = 2.dp,
            ) {
                Row(
                    Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = ThoduRed, modifier = Modifier.size(40.dp))
                    Text(stringResource(R.string.sos_subtitle), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (focusMember != null) {
                GradientActionPill(
                    title = stringResource(R.string.sos_call_now, focusName),
                    topColor = ThoduRed,
                    bottomColor = ThoduRedDark,
                    leading = {
                        Icon(Icons.Filled.Call, null, tint = Color.White, modifier = Modifier.size(36.dp))
                    },
                    onClick = callFocus,
                )

                GradientActionPill(
                    title = stringResource(R.string.sos_whatsapp, focusName),
                    topColor = ThoduOrange,
                    bottomColor = ThoduOrangeDark,
                    leading = {
                        Icon(Icons.Filled.LocationOn, null, tint = Color.White, modifier = Modifier.size(36.dp))
                    },
                    onClick = {
                        shareToWhatsApp(
                            context = context,
                            phone = focusMember.phone,
                            message = buildSosMessage(coords?.first, coords?.second, battery),
                        )
                    },
                )
            }

            // Emergency Services 112
            val call112 = rememberCaller("112")
            GradientActionPill(
                title = stringResource(R.string.sos_call_112),
                topColor = Color(0xFF8E0000),
                bottomColor = Color(0xFF5C0000),
                leading = {
                    Icon(Icons.Filled.LocalPolice, null, tint = Color.White, modifier = Modifier.size(34.dp))
                },
                onClick = call112,
            )

            if (backupMember != null) {
                OutlinedButton(
                    onClick = callBackup,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, ThoduRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, tint = ThoduRed)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        stringResource(R.string.backup_call, backupMember.name),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ThoduRedDark,
                    )
                }
            }

            GoBackButton(onClick = onBack)
        }
    }
}
