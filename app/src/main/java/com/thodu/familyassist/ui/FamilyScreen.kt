package com.thodu.familyassist.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thodu.familyassist.R
import com.thodu.familyassist.data.FamilyMember
import com.thodu.familyassist.util.saveAvatarUri
import java.util.Locale

@Composable
fun FamilyScreen(
    isFirstRun: Boolean,
    parentName: String,
    members: List<FamilyMember>,
    focusId: String,
    onSaveParentName: (String) -> Unit,
    onAddMember: (name: String, phone: String, photoPath: String?, makeFocus: Boolean) -> Unit,
    onUpdatePhoto: (id: String, photoPath: String?) -> Unit,
    onSetFocus: (String) -> Unit,
    onDeleteMember: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var yourName by remember(parentName) { mutableStateOf(parentName) }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newPhotoPath by remember { mutableStateOf<String?>(null) }
    var pickingForMemberId by remember { mutableStateOf<String?>(null) }
    var showAddForm by remember(members.isEmpty()) { mutableStateOf(members.isEmpty()) }
    val validNew = newName.isNotBlank() && newPhone.count { it.isDigit() } >= 10
    val showEnSub = remember { Locale.getDefault().language != "en" }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = saveAvatarUri(context, uri)
            val targetId = pickingForMemberId
            if (targetId != null) {
                onUpdatePhoto(targetId, saved)
            } else {
                newPhotoPath = saved
            }
        }
        pickingForMemberId = null
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(ThoduBg),
    ) {
        CurvedGreenHeader(
            title = if (isFirstRun) stringResource(R.string.app_name) else stringResource(R.string.family_title),
            subtitle = if (showEnSub && !isFirstRun) "(Family)" else null,
            icon = { Icon(Icons.Filled.Group, null, tint = Color.White, modifier = Modifier.size(28.dp)) },
            onBack = if (isFirstRun) null else onBack,
            trailing = {
                Surface(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = Color(0xFF263238),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Info banner card matching reference
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ThoduCard),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = BorderStroke(1.dp, Color(0xFFE0EAE4)),
            ) {
                Row(
                    Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.family_setup_subtitle),
                        fontSize = 14.sp,
                        color = Color(0xFF263238),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Image(
                        painter = painterResource(R.drawable.ic_whatsapp),
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                    )
                }
            }

            if (members.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Group, null, tint = ThoduGreen, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(stringResource(R.string.family_saved_title), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (showEnSub) {
                                Text("(Saved Family)", fontSize = 12.sp, color = ThoduMuted)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showAddForm = !showAddForm },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ThoduGreen),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(40.dp),
                    ) {
                        Icon(
                            if (showAddForm) Icons.Filled.Close else Icons.Filled.Add,
                            contentDescription = null,
                            tint = ThoduGreenDark,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(if (showAddForm) R.string.cancel else R.string.add_member_title),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThoduGreenDark,
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ThoduCard),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, Color(0xFFD6E6DC)),
                ) {
                    Column {
                        members.forEachIndexed { index, member ->
                            val isFocus = member.id == focusId
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(if (isFocus) Color(0xFFEAF6EE) else Color.White)
                                    .clickable { onSetFocus(member.id) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isFocus) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isFocus) ThoduGreen else ThoduMuted,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier.clickable {
                                        pickingForMemberId = member.id
                                        photoPicker.launch("image/*")
                                    },
                                ) {
                                    MemberAvatar(
                                        name = member.name,
                                        photoPath = member.photoPath,
                                        size = 42.dp,
                                        bgColor = if (isFocus) ThoduGreen else Color(0xFF90A4AE),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            member.name,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (isFocus) {
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                color = ThoduGreen,
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                Row(
                                                    Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Star,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(11.dp),
                                                    )
                                                    Spacer(Modifier.width(3.dp))
                                                    Text(
                                                        stringResource(R.string.focus_badge),
                                                        color = Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(member.phone, fontSize = 14.sp, color = ThoduMuted)
                                }
                                IconButton(
                                    onClick = { onDeleteMember(member.id) },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete_member),
                                        tint = ThoduMuted,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            if (index < members.lastIndex) {
                                HorizontalDivider(color = Color(0xFFEEEEEE))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showAddForm) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ThoduCard),
                    border = BorderStroke(1.dp, Color(0xFFD6E4D9)),
                ) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(R.string.add_member_title), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE8F5E9))
                                    .border(1.5.dp, ThoduGreen, CircleShape)
                                    .clickable {
                                        pickingForMemberId = null
                                        photoPicker.launch("image/*")
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (newPhotoPath != null) {
                                    MemberAvatar(name = newName, photoPath = newPhotoPath, size = 56.dp)
                                } else {
                                    Icon(Icons.Filled.AddAPhoto, null, tint = ThoduGreen, modifier = Modifier.size(26.dp))
                                }
                            }
                            Text(
                                stringResource(R.string.pick_photo_hint),
                                fontSize = 13.sp,
                                color = ThoduMuted,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it.take(40) },
                            label = { Text(stringResource(R.string.member_name), fontSize = 14.sp) },
                            textStyle = TextStyle(fontSize = 17.sp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newPhone,
                            onValueChange = { newPhone = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                            label = { Text(stringResource(R.string.member_phone), fontSize = 14.sp) },
                            placeholder = { Text(stringResource(R.string.member_phone_hint), fontSize = 13.sp) },
                            textStyle = TextStyle(fontSize = 17.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                onAddMember(newName, newPhone, newPhotoPath, true)
                                newName = ""
                                newPhone = ""
                                newPhotoPath = null
                                showAddForm = false
                            },
                            enabled = validNew,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ThoduBlue, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.add_member_btn), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = yourName,
                onValueChange = {
                    yourName = it.take(30)
                    onSaveParentName(yourName)
                },
                leadingIcon = { Icon(Icons.Filled.Person, null, tint = ThoduMuted) },
                label = { Text(stringResource(R.string.parent_name_optional), fontSize = 14.sp) },
                textStyle = TextStyle(fontSize = 17.sp),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (members.isNotEmpty()) {
                GradientActionPill(
                    title = stringResource(R.string.done),
                    subtitle = if (showEnSub) "(Done)" else null,
                    topColor = Color(0xFF1A9D45),
                    bottomColor = ThoduGreenDark,
                    leading = {
                        Icon(Icons.Filled.CheckCircle, null, tint = Color.White, modifier = Modifier.size(32.dp))
                    },
                    onClick = {
                        onSaveParentName(yourName)
                        onDone()
                    },
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        if (!isFirstRun) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                GoBackButton(onClick = onBack)
            }
        }
    }
}
