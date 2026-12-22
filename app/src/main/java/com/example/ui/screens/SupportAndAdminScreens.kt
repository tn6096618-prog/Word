package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.Curriculum
import com.example.data.SupportTicket
import com.example.ui.components.AdventureCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SupportScreen(
    tickets: List<SupportTicket>,
    onBack: () -> Unit,
    onSubmitTicket: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar("الدعم والمساعدة", "محادثاتك خاصة مع فريق الإدارة", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                AdventureCard(borderColor = GoldPrimary.copy(alpha = 0.45f)) {
                    Text("إرسال رسالة دعم جديدة", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("عنوان المشكلة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("وصف المشكلة") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )
                    Spacer(Modifier.height(10.dp))
                    GoldPrimaryButton(
                        text = "إرسال الطلب",
                        enabled = subject.trim().length >= 2 && message.trim().length >= 4,
                        onClick = {
                            onSubmitTicket(subject, message)
                            subject = ""
                            message = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item { Text("رسائلك السابقة (${tickets.size})", style = MaterialTheme.typography.titleSmall, color = TextSecondary) }
            items(tickets, key = { it.id }) { t ->
                AdventureCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t.subject, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                        StatusBadge(t.status)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(t.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    if (t.adminReply.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = CharcoalElevated, border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.4f))) {
                            Text("رد الإدارة: ${t.adminReply}", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminScreen(
    curricula: List<Curriculum>,
    tickets: List<SupportTicket>,
    onBack: () -> Unit,
    onCreateCurriculum: (String, String, Boolean) -> Unit,
    onTogglePublished: (Curriculum) -> Unit,
    onAddWordToCurriculum: (String, String, String, String) -> Unit,
    onDeleteCurriculum: (String) -> Unit,
    onReplyTicket: (String, String, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }
    var newTitle by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    var addWordFor by remember { mutableStateOf<Curriculum?>(null) }
    var replyFor by remember { mutableStateOf<SupportTicket?>(null) }

    addWordFor?.let { c ->
        var en by remember { mutableStateOf("") }
        var ar by remember { mutableStateOf("") }
        var ex by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addWordFor = null },
            containerColor = CharcoalElevated,
            title = { Text("إضافة كلمة إلى «${c.title}»", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = en, onValueChange = { en = it }, label = { Text("English") }, singleLine = true, colors = darkFieldColors())
                    OutlinedTextField(value = ar, onValueChange = { ar = it }, label = { Text("العربية") }, singleLine = true, colors = darkFieldColors())
                    OutlinedTextField(value = ex, onValueChange = { ex = it }, label = { Text("مثال") }, colors = darkFieldColors())
                }
            },
            dismissButton = { TextButton(onClick = { addWordFor = null }) { Text("إلغاء", color = TextSecondary) } },
            confirmButton = {
                TextButton(onClick = {
                    if (en.isNotBlank() && ar.isNotBlank()) { onAddWordToCurriculum(c.id, en, ar, ex); addWordFor = null }
                }) { Text("إضافة", color = GoldPrimary) }
            }
        )
    }

    replyFor?.let { t ->
        var replyText by remember { mutableStateOf(t.adminReply) }
        AlertDialog(
            onDismissRequest = { replyFor = null },
            containerColor = CharcoalElevated,
            title = { Text("الرد على: ${t.studentName}", color = TextPrimary) },
            text = {
                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("الرد") }, minLines = 3, colors = darkFieldColors())
            },
            dismissButton = { TextButton(onClick = { replyFor = null }) { Text("إلغاء", color = TextSecondary) } },
            confirmButton = {
                Row {
                    TextButton(onClick = { if (replyText.isNotBlank()) { onReplyTicket(t.id, replyText, false); replyFor = null } }) {
                        Text("إرسال رد", color = GoldPrimary)
                    }
                    TextButton(onClick = { if (replyText.isNotBlank()) { onReplyTicket(t.id, replyText, true); replyFor = null } }) {
                        Text("حل الطلب", color = SuccessEmerald)
                    }
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        OverlayTopBar("لوحة الإدارة", "صلاحية محمية بقواعد الأمان", onBack = onBack)
        TabRow(selectedTabIndex = tab, containerColor = CharcoalElevated, contentColor = GoldPrimary) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("المناهج (${curricula.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الدعم (${tickets.size})") })
        }

        if (tab == 0) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    AdventureCard {
                        Text("إنشاء منهج جديد", style = MaterialTheme.typography.titleSmall, color = GoldBright)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text("اسم المنهج") }, modifier = Modifier.fillMaxWidth(), colors = darkFieldColors())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = newDesc, onValueChange = { newDesc = it }, label = { Text("وصف مختصر") }, modifier = Modifier.fillMaxWidth(), colors = darkFieldColors())
                        Spacer(Modifier.height(8.dp))
                        GoldPrimaryButton("إنشاء ونشر", enabled = newTitle.trim().length >= 2, onClick = {
                            onCreateCurriculum(newTitle, newDesc, true)
                            newTitle = ""; newDesc = ""
                        }, modifier = Modifier.fillMaxWidth())
                    }
                }
                items(curricula, key = { it.id }) { c ->
                    AdventureCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${c.wordsCount} مفردات • ${if (c.published) "منشور" else "مسودة"}", style = MaterialTheme.typography.bodySmall, color = GoldBright)
                            }
                            IconButton(onClick = { addWordFor = c }) {
                                Icon(Icons.Default.Add, contentDescription = "إضافة كلمة", tint = GoldPrimary)
                            }
                            IconButton(onClick = { onDeleteCurriculum(c.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = ErrorCoral)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = { onTogglePublished(c) }) {
                            Text(if (c.published) "إخفاء عن الطلاب" else "نشر للطلاب", color = GoldPrimary)
                        }
                    }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(tickets, key = { it.id }) { t ->
                    AdventureCard(onClick = { replyFor = t }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${t.studentName}: ${t.subject}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(6.dp))
                            StatusBadge(t.status)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(t.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        if (t.adminReply.isNotBlank()) {
                            Text("ردك: ${t.adminReply}", style = MaterialTheme.typography.labelSmall, color = SuccessEmerald)
                        }
                    }
                }
            }
        }
    }
}
