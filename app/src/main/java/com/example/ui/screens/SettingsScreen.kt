package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.findActivity
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WaslSettings
import com.example.ui.components.ThemePalettePickerRow
import com.example.ui.components.VaultPinDialog
import com.example.ui.components.WaslAvatar
import com.example.ui.theme.WaslPalette

@Composable
fun SettingsScreen(
    profileState: UiState<UserProfile?>,
    profileBootstrapState: UiState<Unit>,
    fallbackShareCode: String,
    firebaseDisplayName: String?,
    firebasePhotoUrl: String? = null,
    isSavingProfile: Boolean = false,
    settings: WaslSettings,
    onRetrySetup: () -> Unit,
    onSelectPalette: (WaslPalette) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleFocusMode: () -> Unit,
    onUpdateProfile: (String, String, Uri?, (Boolean, String?) -> Unit) -> Unit,
    onSaveVaultPin: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val profile = (profileState as? UiState.Success)?.data
    val syncedCode = profile?.waslCode?.trim()?.takeIf { it.isNotBlank() && it != "WSL-..." }
    val fullShareCode = syncedCode
        ?: fallbackShareCode.trim().takeIf { it.isNotBlank() && it != "WSL-..." }.orEmpty()
    val isCodeSynced = syncedCode != null
    val syncError = when {
        profileState is UiState.Error -> profileState.message
        profileBootstrapState is UiState.Error -> profileBootstrapState.message
        profileState is UiState.Success && profile == null && profileBootstrapState !is UiState.Loading ->
            "لم يُنشأ ملفك الشخصي في Firestore بعد — اضغط إعادة المحاولة."
        else -> null
    }
    val displayNameText = profile?.displayName?.takeIf { it.isNotBlank() }
        ?: firebaseDisplayName?.takeIf { it.isNotBlank() }
        ?: if (profileState is UiState.Loading && syncError == null) "جاري التحميل..." else "مستخدم نبض"
    val profilePhotoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() } ?: firebasePhotoUrl

    var showEditProfile by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "الإعدادات والمظهر",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "خصّص ألوان نبض وخصوصية محادثاتك",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Explicit Firebase/Account Sync Error Banner with Retry
            if (syncError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_sync_error_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "خطأ المزامنة",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "تعذرت مزامنة الحساب مع Firebase",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = syncError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onRetrySetup,
                                modifier = Modifier.testTag("retry_profile_sync_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }
            }

            // Profile Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showEditProfile = true }
                                .testTag("profile_avatar_button")
                        ) {
                            WaslAvatar(
                                title = displayNameText,
                                photoUrl = profilePhotoUrl,
                                size = 62.dp,
                                showOnlineDot = isCodeSynced
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayNameText,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = profile?.about ?: "متاح الآن على نبض ✨",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showEditProfile = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "تعديل الملف الشخصي",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Shareable Nabdh Code Card (WSL-xxxxxx)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "معرّف نبض الخاص بك",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = if (isCodeSynced) 0.22f else 0.16f)
                                ) {
                                    Text(
                                        text = when {
                                            isCodeSynced -> "مُزامَن"
                                            syncError != null -> "غير مُزامَن"
                                            else -> "جاري المزامنة..."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = fullShareCode.ifBlank { "غير متاح" },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        copyCodeToClipboard(context, fullShareCode)
                                    },
                                    modifier = Modifier.testTag("copy_wasl_code_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "نسخ معرّف نبض",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        shareCodeWithChooser(context, fullShareCode)
                                    },
                                    modifier = Modifier.testTag("share_wasl_code_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = "مشاركة معرّف نبض",
                                        tint = Color.White
                                    )
                                }
                            }
                            Text(
                                text = if (isCodeSynced) {
                                    "شارك هذا الرمز مع أصدقائك لبدء محادثة خاصة فوراً بدون رقم هاتف."
                                } else {
                                    "الرمز جاهز للنسخ، لكن يجب إتمام المزامنة مع Firebase ليتمكن أصدقاؤك من العثور عليك."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }

            // Color Palette Switcher (directly honoring "change the color")
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "هوية الألوان (اختر لون تطبيقك)",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        ThemePalettePickerRow(
                            selectedPalette = settings.palette,
                            onSelect = onSelectPalette
                        )
                    }
                }
            }

            // Toggles Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        SettingToggleRow(
                            icon = Icons.Rounded.DarkMode,
                            title = "الوضع الداكن",
                            subtitle = "تباين مريح للعين ليلاً",
                            checked = settings.darkTheme,
                            onCheckedChange = onToggleDarkTheme,
                            testTag = "dark_mode_switch"
                        )
                        SettingToggleRow(
                            icon = Icons.Rounded.Bedtime,
                            title = "وضع التركيز الهادئ",
                            subtitle = "إخفاء شارات التنبيه غير المقروءة مؤقتاً",
                            checked = settings.focusMode,
                            onCheckedChange = { onToggleFocusMode() },
                            testTag = "focus_mode_switch"
                        )
                    }
                }
            }

            // Secret Vault PIN Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الخزنة السرية", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (settings.hasVaultPin) "محمية برمز من 4 أرقام"
                                else "عيّن رمزاً لقفل وإخفاء محادثاتك الخاصة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showPinDialog = true },
                            modifier = Modifier.testTag("manage_vault_pin_button")
                        ) {
                            Text(if (settings.hasVaultPin) "تغيير" else "تعيين")
                        }
                    }
                }
            }

            // Sign out button
            item {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تسجيل الخروج", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showEditProfile) {
        EditProfileDialog(
            initialName = profile?.displayName?.takeIf { it.isNotBlank() }
                ?: firebaseDisplayName.orEmpty(),
            initialAbout = profile?.about?.takeIf { it.isNotBlank() } ?: "متاح الآن على نبض ✨",
            currentPhotoUrl = profilePhotoUrl,
            isSaving = isSavingProfile,
            onDismiss = {
                if (!isSavingProfile) showEditProfile = false
            },
            onSave = { name, about, photoUri, onResult ->
                onUpdateProfile(name, about, photoUri) { success, errorMsg ->
                    if (success) {
                        showEditProfile = false
                    } else {
                        onResult(errorMsg ?: "تعذر حفظ الملف الشخصي")
                    }
                }
            }
        )
    }

    if (showPinDialog) {
        VaultPinDialog(
            title = if (settings.hasVaultPin) "تغيير رمز الخزنة" else "تعيين رمز الخزنة السرية",
            subtitle = "سيُطلب هذا الرمز لفتح مجلد الخزنة السرية وإظهار المحادثات المقفلة.",
            confirmLabel = "حفظ الرمز",
            onDismiss = { showPinDialog = false },
            onSubmit = { pin ->
                showPinDialog = false
                onSaveVaultPin(pin)
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialAbout: String,
    currentPhotoUrl: String?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Uri?, (String) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var about by remember { mutableStateOf(initialAbout) }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri
            errorText = null
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("تعديل الملف الشخصي") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isSaving) {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("pick_profile_photo_avatar")
                ) {
                    if (selectedPhotoUri != null) {
                        AsyncImage(
                            model = selectedPhotoUri,
                            contentDescription = "الصورة المختارة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        WaslAvatar(
                            title = name.ifBlank { "مستخدم نبض" },
                            photoUrl = currentPhotoUrl,
                            size = 88.dp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "اختيار صورة شخصية",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !isSaving,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("pick_profile_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (selectedPhotoUri != null) "تغيير الصورة" else "اختيار صورة من المعرض")
                    }
                    if (selectedPhotoUri != null && !isSaving) {
                        TextButton(onClick = { selectedPhotoUri = null }) {
                            Text("إلغاء")
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= 80) {
                            name = it
                            errorText = null
                        }
                    },
                    label = { Text("الاسم الظاهر") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )
                OutlinedTextField(
                    value = about,
                    onValueChange = { if (it.length <= 160) about = it },
                    label = { Text("النبذة") },
                    maxLines = 2,
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_about_input")
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_error_text")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorText = null
                    onSave(name, about, selectedPhotoUri) { msg ->
                        errorText = msg
                    }
                },
                enabled = name.isNotBlank() && !isSaving,
                modifier = Modifier.testTag("save_profile_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (selectedPhotoUri != null) "جاري الرفع..." else "جاري الحفظ...")
                } else {
                    Text("حفظ")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("إلغاء") }
        }
    )
}

private fun copyCodeToClipboard(context: Context, rawCode: String) {
    val toastContext = context.applicationContext
    val fullCode = rawCode.trim()
    if (fullCode.isBlank() || fullCode == "WSL-...") {
        Toast.makeText(toastContext, "تعذر النسخ: المعرّف غير جاهز بعد", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val clipboardManager = toastContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboardManager == null) {
            Toast.makeText(toastContext, "تعذر الوصول إلى حافظة الجهاز", Toast.LENGTH_SHORT).show()
            return
        }
        val clip = ClipData.newPlainText("nabdh_user_id", fullCode)
        clipboardManager.setPrimaryClip(clip)
        Toast.makeText(toastContext, "تم نسخ معرّفك بنجاح", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Log.e("SettingsScreen", "Failed to copy user code to clipboard", e)
        Toast.makeText(
            toastContext,
            "تعذر نسخ المعرّف: ${e.localizedMessage ?: "خطأ غير متوقع"}",
            Toast.LENGTH_SHORT
        ).show()
    }
}

private fun shareCodeWithChooser(context: Context, rawCode: String) {
    val toastContext = context.applicationContext
    val fullCode = rawCode.trim()
    if (fullCode.isBlank() || fullCode == "WSL-...") {
        Toast.makeText(toastContext, "تعذر المشاركة: المعرّف غير جاهز بعد", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "معرّف نبض الخاص بي")
            putExtra(Intent.EXTRA_TEXT, "أضفني على تطبيق نبض باستخدام معرّفي: $fullCode")
        }
        val chooser = Intent.createChooser(sendIntent, "مشاركة معرّف نبض")
        val activity = context.findActivity()
        if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
            activity.startActivity(chooser)
        } else {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            toastContext.startActivity(chooser)
        }
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(toastContext, "لا يوجد تطبيق متاح للمشاركة على هذا الجهاز", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Log.e("SettingsScreen", "Failed to open share chooser", e)
        Toast.makeText(
            toastContext,
            "تعذر فتح قائمة المشاركة: ${e.localizedMessage ?: "خطأ غير متوقع"}",
            Toast.LENGTH_SHORT
        ).show()
    }
}

