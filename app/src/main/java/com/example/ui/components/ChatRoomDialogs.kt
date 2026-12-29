package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DisappearingOption

@Composable
fun NewChatByCodeDialog(
    onDismiss: () -> Unit,
    onStartChat: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("محادثة جديدة برمز نبض") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "اطلب من صديقك معرّف نبض من صفحة الإعدادات وأدخله هنا لبدء محادثة فورية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(20) },
                    label = { Text("مثال: WSL-AB12CD") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_chat_code_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onStartChat(code) },
                enabled = code.trim().length >= 6,
                modifier = Modifier.testTag("start_chat_by_code_confirm")
            ) {
                Text("بدء المحادثة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun NewGroupDialog(
    onDismiss: () -> Unit,
    onCreateGroup: (String, String, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }
    var selectedSec by remember { mutableLongStateOf(0L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء مجموعة جديدة") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("اسم المجموعة") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_group_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 240) description = it },
                    label = { Text("وصف مختصر (اختياري)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it.uppercase().take(20) },
                    label = { Text("دعوة صديق برمزه (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("مؤقت اختفاء الرسائل", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DisappearingOption.entries.forEach { opt ->
                        FilterChip(
                            selected = selectedSec == opt.seconds,
                            onClick = { selectedSec = opt.seconds },
                            label = { Text(opt.shortLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreateGroup(title, description, selectedSec, inviteCode) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("create_group_confirm_button")
            ) {
                Text("إنشاء")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun CreatePollDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("استطلاع رأي تفاعلي") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { if (it.length <= 200) question = it },
                    label = { Text("سؤال الاستطلاع") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poll_question_input")
                )
                options.forEachIndexed { idx, value ->
                    OutlinedTextField(
                        value = value,
                        onValueChange = { options[idx] = it.take(60) },
                        label = { Text("خيار ${idx + 1}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (options.size < 6) {
                    TextButton(onClick = { options.add("") }) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إضافة خيار")
                    }
                }
            }
        },
        confirmButton = {
            val validOptions = options.map { it.trim() }.filter { it.isNotBlank() }
            Button(
                onClick = { onSubmit(question, validOptions) },
                enabled = question.isNotBlank() && validOptions.size >= 2,
                modifier = Modifier.testTag("poll_submit_button")
            ) {
                Text("إرسال الاستطلاع")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun CreateChecklistDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    val items = remember { mutableStateListOf("", "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("قائمة مهام مشتركة") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 160) title = it },
                    label = { Text("عنوان القائمة") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checklist_title_input")
                )
                items.forEachIndexed { idx, value ->
                    OutlinedTextField(
                        value = value,
                        onValueChange = { items[idx] = it.take(80) },
                        label = { Text("مهمة ${idx + 1}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (items.size < 10) {
                    TextButton(onClick = { items.add("") }) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إضافة مهمة")
                    }
                }
            }
        },
        confirmButton = {
            val validItems = items.map { it.trim() }.filter { it.isNotBlank() }
            Button(
                onClick = { onSubmit(title, validItems) },
                enabled = validItems.isNotEmpty(),
                modifier = Modifier.testTag("checklist_submit_button")
            ) {
                Text("إرسال القائمة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun CreateReminderDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var dueLabel by remember { mutableStateOf("اليوم • 8:00 م") }
    val presets = listOf("بعد ساعة", "اليوم • 8:00 م", "غداً صباحاً", "نهاية الأسبوع")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة تذكير داخل المحادثة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 300) text = it },
                    label = { Text("ما الذي تريد تذكره؟") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_text_input")
                )
                OutlinedTextField(
                    value = dueLabel,
                    onValueChange = { if (it.length <= 120) dueLabel = it },
                    label = { Text("موعد التذكير") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.take(2).forEach { preset ->
                        FilterChip(
                            selected = dueLabel == preset,
                            onClick = { dueLabel = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.drop(2).forEach { preset ->
                        FilterChip(
                            selected = dueLabel == preset,
                            onClick = { dueLabel = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(text, dueLabel) },
                enabled = text.isNotBlank() && dueLabel.isNotBlank(),
                modifier = Modifier.testTag("reminder_submit_button")
            ) {
                Text("حفظ التذكير")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun DisappearingTimerDialog(
    currentSeconds: Long,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
        title = { Text("مؤقت اختفاء الرسائل") },
        text = {
            Column {
                Text(
                    "الرسائل الجديدة في هذه المحادثة ستختفي تلقائياً بعد المدة المختارة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                DisappearingOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(option.seconds) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentSeconds == option.seconds,
                            onClick = { onSelect(option.seconds) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(option.labelAr, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}
