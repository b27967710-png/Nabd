package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.HubItemEntry
import com.example.ui.components.EmptyChatsState

@Composable
fun HubTasksScreen(
    hubItems: List<HubItemEntry>,
    onOpenChatId: (String) -> Unit,
    onGoToChats: () -> Unit
) {
    var selectedType by remember { mutableStateOf("all") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "مساحة المهام والاستطلاعات",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "ميزة حصرية في وصل تجمع كل الاستطلاعات والمهام والتذكيرات من محادثاتك",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "all" to "الكل",
                        "poll" to "الاستطلاعات",
                        "checklist" to "المهام",
                        "reminder" to "التذكيرات"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedType == key,
                            onClick = { selectedType = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("hub_filter_$key")
                        )
                    }
                }
            }
        }

        val filtered = remember(hubItems, selectedType) {
            if (selectedType == "all") hubItems else hubItems.filter { it.message.messageType == selectedType }
        }

        if (filtered.isEmpty()) {
            EmptyChatsState(
                title = "لا توجد عناصر تفاعلية بعد",
                subtitle = "افتح أي محادثة واضغط زر الإرفاق (+) لإضافة استطلاع رأي أو قائمة مهام أو تذكير وسيظهر هنا فوراً.",
                primaryLabel = "افتح المحادثات",
                onPrimaryClick = onGoToChats
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { "${it.chatId}_${it.message.id}" }) { entry ->
                    val msg = entry.message
                    val icon = when (msg.messageType) {
                        "poll" -> Icons.Rounded.Poll
                        "checklist" -> Icons.Rounded.CheckBox
                        else -> Icons.Rounded.Alarm
                    }
                    val badgeLabel = when (msg.messageType) {
                        "poll" -> "استطلاع رأي"
                        "checklist" -> "قائمة مهام"
                        else -> "تذكير • ${msg.reminderLabel.orEmpty()}"
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenChatId(entry.chatId) }
                            .testTag("hub_item_${msg.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = badgeLabel,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = entry.chatTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = msg.pollQuestion ?: msg.text,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (msg.messageType == "checklist") {
                                val list = msg.parsedChecklist()
                                val done = list.count { it.done }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { if (list.isEmpty()) 0f else done.toFloat() / list.size },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "تم إنجاز $done من ${list.size} مهام",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (msg.messageType == "poll") {
                                val totalVotes = msg.pollVotes?.size ?: 0
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "عدد المصوتين: $totalVotes • اضغط لفتح المحادثة والتصويت",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
