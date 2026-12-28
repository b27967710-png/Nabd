package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    settings: WaslSettings,
    onSelectPalette: (WaslPalette) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleFocusMode: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onSaveVaultPin: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val profile = (profileState as? UiState.Success)?.data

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
                        text = "خصّص ألوان وصل وخصوصية محادثاتك",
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
                        WaslAvatar(
                            title = profile?.displayName ?: "وصل",
                            photoUrl = profile?.photoUrl,
                            size = 62.dp,
                            showOnlineDot = true
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName?.ifBlank { "مستخدم وصل" } ?: "جاري التحميل...",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = profile?.about ?: "متاح الآن على وصل ✨",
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

            // Shareable Wasl Code Card
            item {
                val code = profile?.waslCode.orEmpty()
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
                            Text(
                                text = "معرّف وصل الخاص بك",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = code.ifBlank { "WSL-..." },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (code.isNotBlank()) {
                                            clipboard.setText(AnnotatedString(code))
                                            Toast.makeText(context, "تم نسخ الرمز", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.testTag("copy_wasl_code_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "نسخ معرّف وصل",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (code.isNotBlank()) {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "أضفني على تطبيق وصل باستخدام رمزي: $code"
                                                )
                                            }
                                            context.startActivity(
                                                Intent.createChooser(sendIntent, "مشاركة معرّف وصل")
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("share_wasl_code_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = "مشاركة معرّف وصل",
                                        tint = Color.White
                                    )
                                }
                            }
                            Text(
                                text = "شارك هذا الرمز مع أصدقائك لبدء محادثة خاصة فوراً بدون رقم هاتف.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f)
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
            initialName = profile?.displayName.orEmpty(),
            initialAbout = profile?.about.orEmpty(),
            onDismiss = { showEditProfile = false },
            onSave = { name, about ->
                showEditProfile = false
                onUpdateProfile(name, about)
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
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var about by remember { mutableStateOf(initialAbout) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل الملف الشخصي") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("الاسم الظاهر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = about,
                    onValueChange = { if (it.length <= 160) about = it },
                    label = { Text("النبذة") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, about) }, enabled = name.isNotBlank()) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
