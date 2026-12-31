package com.example.notices

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NoticeEntity
import com.example.data.UserEntity
import com.example.domain.LocalAppLanguage
import com.example.domain.NoticeCategory
import com.example.domain.tr
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.formatDateTime

@Composable
fun NoticesContent(
    currentUser: UserEntity,
    isAdmin: Boolean,
    notices: List<NoticeEntity>,
    onSaveNotice: (NoticeEntity) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (isAdmin) {
            item {
                Button(
                    onClick = { showCreate = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr(lang, "নতুন নোটিশ প্রকাশ করুন", "Publish Notice"))
                }
            }
        }
        if (notices.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Campaign,
                    title = tr(lang, "কোনো নোটিশ নেই", "No notices published"),
                    subtitle = tr(lang, "গুরুত্বপূর্ণ ঘোষণা ও নোটিশ এখানে প্রদর্শিত হবে।", "Announcements and official notices appear here.")
                )
            }
        } else {
            items(notices, key = { it.id }) { n ->
                val cat = NoticeCategory.fromNameSafe(n.category)
                RaktBondhuCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        val semantic = LocalSemanticColors.current
                        StatusPill(
                            label = if (n.isImportant) tr(lang, "গুরুত্বপূর্ণ", "Important") else cat.label(lang.isBangla),
                            textColor = if (n.isImportant) semantic.danger else semantic.info,
                            backgroundColor = if (n.isImportant) semantic.dangerBg else semantic.infoBg
                        )
                        if (isAdmin) {
                            IconButton(onClick = { onDeleteNotice(n.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = semantic.danger)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(n.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(n.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${n.authorName} • ${formatDateTime(n.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(NoticeCategory.GENERAL.name) }
        var important by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(tr(lang, "নতুন নোটিশ", "Publish Notice")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(lang, "শিরোনাম *", "Title *")) }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(tr(lang, "বিস্তারিত *", "Message *")) }, minLines = 2, maxLines = 4)
                    DropdownPickerField(
                        label = tr(lang, "বিভাগ", "Category"),
                        selectedValue = category,
                        options = NoticeCategory.entries.map { it.name },
                        optionLabel = { NoticeCategory.fromNameSafe(it).label(lang.isBangla) },
                        onOptionSelected = { category = it }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = important, onCheckedChange = { important = it })
                        Text(tr(lang, "গুরুত্বপূর্ণ ঘোষণা হিসেবে চিহ্নিত করুন", "Mark as important"))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onSaveNotice(
                            NoticeEntity(
                                title = title.trim(),
                                body = body.trim(),
                                category = category,
                                isImportant = important,
                                authorUid = currentUser.uid,
                                authorName = currentUser.fullName
                            )
                        )
                        showCreate = false
                    }
                }) { Text(tr(lang, "প্রকাশ", "Publish")) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text(tr(lang, "বাতিল", "Cancel")) }
            }
        )
    }
}
