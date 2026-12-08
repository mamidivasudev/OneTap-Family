package com.thodu.familyassist.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import com.thodu.familyassist.R
import com.thodu.familyassist.data.FamilyMember
import com.thodu.familyassist.util.buildCabMessage
import com.thodu.familyassist.util.fetchBestLocation
import com.thodu.familyassist.util.getBatteryPercent
import com.thodu.familyassist.util.hasLocationPermission
import com.thodu.familyassist.util.shareToWhatsApp
import com.thodu.familyassist.util.toast

private sealed interface LocState {
    data object Loading : LocState
    data object Failed : LocState
    data class Ready(val lat: Double, val lng: Double) : LocState
}

/**
 * Cab request matching reference UI: pickup status pill, 6 quick destination tiles,
 * voice/text input, WhatsApp hint, and Share/Done buttons.
 */
private data class CabPreset(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
)

@Composable
fun CabScreen(
    focusMember: FamilyMember?,
    savedDestinations: List<String>,
    presetLocations: Map<String, String>,
    onSavePresetLocation: (key: String, address: String) -> Unit,
    onSaveDestination: (String) -> Unit,
    onRemoveDestination: (String) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val focusName = focusMember?.name ?: stringResource(R.string.family_fallback)
    var destination by remember { mutableStateOf("") }
    var loc by remember { mutableStateOf<LocState>(LocState.Loading) }
    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    var showEditPresets by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        granted = result.values.any { it }
        if (!granted) loc = LocState.Failed
    }
    LaunchedEffect(Unit) {
        if (!granted) {
            locationLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }
    LaunchedEffect(granted) {
        if (granted) {
            val found = fetchBestLocation(context)
            loc = if (found != null) LocState.Ready(found.latitude, found.longitude) else LocState.Failed
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) destination = spoken
        }
    }

    val presets = listOf(
        CabPreset("home", stringResource(R.string.cab_place_home), Icons.Filled.Home, Color(0xFFE65100)),
        CabPreset("hospital", stringResource(R.string.cab_place_hospital), Icons.Filled.LocalHospital, ThoduRed),
        CabPreset("temple", stringResource(R.string.cab_place_temple), Icons.Filled.TempleHindu, Color(0xFFF9A825)),
        CabPreset("market", stringResource(R.string.cab_place_market), Icons.Filled.ShoppingCart, Color(0xFFEF6C00)),
        CabPreset("station", stringResource(R.string.cab_place_station), Icons.Filled.Train, ThoduBlue),
        CabPreset("airport", stringResource(R.string.cab_place_airport), Icons.Filled.Flight, ThoduTeal),
    )

    if (showEditPresets) {
        EditPresetLocationsDialog(
            presets = presets,
            current = presetLocations,
            currentCoords = (loc as? LocState.Ready)?.let { it.lat to it.lng },
            onSave = { key, addr -> onSavePresetLocation(key, addr) },
            onDismiss = { showEditPresets = false },
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(ThoduBg)
            .verticalScroll(rememberScrollState()),
    ) {
        CurvedGreenHeader(
            title = stringResource(R.string.cab_title),
            icon = { Icon(Icons.Filled.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(30.dp)) },
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Pickup location pill
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFE6F5EC),
                border = BorderStroke(1.dp, Color(0xFFB5DEC4)),
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.LocationOn, null, tint = ThoduBlue, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    when (loc) {
                        LocState.Loading -> {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.cab_pickup_loading), fontSize = 15.sp, color = ThoduMuted)
                        }
                        LocState.Failed -> Text(stringResource(R.string.cab_pickup_failed), fontSize = 15.sp, color = ThoduMuted)
                        is LocState.Ready -> Text(stringResource(R.string.cab_pickup), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Destination card with 6 quick tiles + voice/text input
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ThoduCard),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, Color(0xFFE0EAE4)),
            ) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.LocationOn, null, tint = ThoduRed, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.cab_destination),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = { showEditPresets = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ThoduGreen),
                            modifier = Modifier.height(34.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        ) {
                            Icon(Icons.Filled.EditLocationAlt, null, tint = ThoduGreenDark, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                stringResource(R.string.cab_set_locations),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ThoduGreenDark,
                            )
                        }
                    }

                    presets.chunked(3).forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            row.forEach { preset ->
                                val savedAddr = presetLocations[preset.key]
                                val targetText = if (!savedAddr.isNullOrBlank()) {
                                    "${preset.label} ($savedAddr)"
                                } else {
                                    preset.label
                                }
                                val selected = destination == targetText || destination.equals(preset.label, ignoreCase = true)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(84.dp)
                                        .clickable { destination = targetText },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) Color(0xFFE8F5E9) else Color(0xFFF9FBF9),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) ThoduGreen else Color(0xFFDDE5DF),
                                    ),
                                ) {
                                    Box(Modifier.fillMaxSize()) {
                                        if (!savedAddr.isNullOrBlank()) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = ThoduGreen,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(14.dp),
                                            )
                                        }
                                        Column(
                                            Modifier
                                                .fillMaxSize()
                                                .padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(preset.icon, null, tint = preset.tint, modifier = Modifier.size(28.dp))
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                preset.label,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                lineHeight = 15.sp,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = destination,
                            onValueChange = { destination = it.take(120) },
                            placeholder = { Text(stringResource(R.string.cab_or_type), fontSize = 14.sp) },
                            textStyle = TextStyle(fontSize = 17.sp),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                        if (destination.isNotBlank() && savedDestinations.none { it.equals(destination.trim(), ignoreCase = true) }) {
                            FilledIconButton(
                                onClick = { onSaveDestination(destination.trim()) },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = ThoduBlue),
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = stringResource(R.string.cab_save_btn), tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                        FilledIconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.cab_destination))
                                }
                                try {
                                    speechLauncher.launch(intent)
                                } catch (_: ActivityNotFoundException) {
                                    toast(context, R.string.no_speech)
                                }
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = ThoduGreen),
                            shape = CircleShape,
                            modifier = Modifier.size(54.dp),
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = stringResource(R.string.cab_speak), tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }

                    if (savedDestinations.isNotEmpty()) {
                        Text(stringResource(R.string.cab_saved_title), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ThoduMuted)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            savedDestinations.forEach { place ->
                                val selected = destination.equals(place, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) Color(0xFFE8F5E9) else Color(0xFFF1F5F9),
                                    border = BorderStroke(1.dp, if (selected) ThoduGreen else Color(0xFFCFD8DC)),
                                    modifier = Modifier.clickable { destination = place },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(place, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = null,
                                            tint = ThoduMuted,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onRemoveDestination(place) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            GradientActionPill(
                title = stringResource(R.string.share_to_whatsapp, focusName),
                topColor = if (destination.isNotBlank()) Color(0xFF1A9D45) else Color(0xFF9E9E9E),
                bottomColor = if (destination.isNotBlank()) ThoduGreenDark else Color(0xFF757575),
                leading = {
                    Image(painterResource(R.drawable.ic_whatsapp), null, modifier = Modifier.size(34.dp))
                },
                onClick = {
                    if (destination.isBlank()) {
                        toast(context, R.string.cab_destination)
                        return@GradientActionPill
                    }
                    val ready = loc as? LocState.Ready
                    val msg = buildCabMessage(
                        destination = destination.trim(),
                        lat = ready?.lat,
                        lng = ready?.lng,
                        batteryPct = getBatteryPercent(context),
                    )
                    shareToWhatsApp(
                        context = context,
                        phone = focusMember?.phone.orEmpty(),
                        message = msg,
                    )
                },
            )

            OutlinedPillButton(text = stringResource(R.string.done), onClick = onDone)
            GoBackButton(onClick = onBack)
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun EditPresetLocationsDialog(
    presets: List<CabPreset>,
    current: Map<String, String>,
    currentCoords: Pair<Double, Double>?,
    onSave: (key: String, address: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val draft = remember(current) {
        presets.associate { it.key to androidx.compose.runtime.mutableStateOf(current[it.key].orEmpty()) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.cab_set_locations_title), fontSize = 19.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.cab_set_locations_hint), fontSize = 13.sp, color = ThoduMuted)
                presets.forEach { preset ->
                    val state = draft.getValue(preset.key)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = state.value,
                            onValueChange = { state.value = it.take(120) },
                            label = { Text(preset.label, fontSize = 13.sp) },
                            placeholder = { Text(stringResource(R.string.cab_addr_placeholder), fontSize = 12.sp) },
                            textStyle = TextStyle(fontSize = 14.sp),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        if (currentCoords != null) {
                            IconButton(
                                onClick = {
                                    state.value = "https://maps.google.com/?q=${currentCoords.first},${currentCoords.second}"
                                },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    Icons.Filled.MyLocation,
                                    contentDescription = stringResource(R.string.cab_use_gps),
                                    tint = ThoduBlue,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    presets.forEach { preset ->
                        onSave(preset.key, draft.getValue(preset.key).value)
                    }
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.save), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), fontSize = 15.sp)
            }
        },
    )
}
