package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ChatMessage
import com.example.domain.IngredientSwapper
import com.example.domain.SwapEntry
import com.example.ui.MainUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportyCard
import com.example.ui.theme.AmberEnergy
import com.example.ui.theme.CyanHydration
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.VioletRecovery

private val QUICK_EMERGENCY_CHIPS = listOf(
    "بی‌حالم / افت قند دارم",
    "عضله‌ام گرفته",
    "گشنمه",
    "خوابم نمیبره",
    "کراتین و مکمل",
    "مرغ ندارم"
)

@Composable
fun DoctorSwapScreen(
    state: MainUiState,
    initialSubTab: Int = 0,
    onSendDoctorMessage: (String, Boolean) -> Unit,
    onRunOfflineFallback: () -> Unit,
    onDismissAiError: () -> Unit,
    onLearnCustomSwap: (String) -> Unit,
    getFeedback: (String, String) -> String?,
    onToggleFeedback: (String, String, String, String) -> Unit
) {
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("doctor_swap_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(
                title = if (selectedTab == 0) "پزشک هوشمند ورزشی" else "موتور جایگزینی هوشمند",
                subtitle = if (selectedTab == 0) {
                    "ترکیب Gemini زنده با موتور علمی آفلاین (۴ مرجع)"
                } else {
                    "معادل‌سازی دقیق ماکرو برای ۱۹ گروه غذایی پرمصرف"
                }
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_doctor_segment")
                ) { Text("پزشک هوشمند") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_swap_segment")
                ) { Text("جایگزین غذا") }
            }
        }

        if (selectedTab == 0) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 6.dp)
            ) {
                Text(
                    text = "یادآوری پزشکی: پاسخ‌ها صرفاً جنبه آموزشی و تغذیه ورزشی دارند و جایگزین ویزیت یا تجویز پزشک نیستند.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            DoctorChatContent(
                state = state,
                onSend = onSendDoctorMessage,
                onRunOfflineFallback = onRunOfflineFallback,
                onDismissError = onDismissAiError,
                getFeedback = getFeedback,
                onToggleFeedback = onToggleFeedback
            )
        } else {
            FoodSwapperContent(
                state = state,
                onLearnCustomSwap = onLearnCustomSwap,
                getFeedback = getFeedback,
                onToggleFeedback = onToggleFeedback
            )
        }
    }
}

@Composable
private fun DoctorChatContent(
    state: MainUiState,
    onSend: (String, Boolean) -> Unit,
    onRunOfflineFallback: () -> Unit,
    onDismissError: () -> Unit,
    getFeedback: (String, String) -> String?,
    onToggleFeedback: (String, String, String, String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.streamingAiText.length) {
        val total = state.messages.size + if (state.isStreamingAi) 1 else 0
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Emergency Quick Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_EMERGENCY_CHIPS.forEach { chip ->
                AssistChip(
                    onClick = { onSend(chip, false) },
                    label = { Text(chip, style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.messages.isEmpty() && !state.isStreamingAi) {
                item {
                    SportyCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "پزشک هوشمند آماده پاسخ‌گویی است",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "می‌توانید از چیپ‌های اضطراری بالا برای دریافت نسخه فوری ۳ دقیقه‌ای استفاده کنید یا هر سوالی درباره رژیم، مکمل، جایگزینی غذا و زمان تمرین بپرسید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { onSend("گزارش کامل وضعیت امروز من", true) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.OfflineBolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("گزارش فوری آفلاین")
                            }
                        }
                    }
                }
            }

            items(state.messages, key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }) { msg ->
                val msgKey = msg.id.ifBlank { msg.text.take(40) }
                ChatBubble(
                    message = msg,
                    sentiment = if (msg.role != "user") getFeedback("doctor", msgKey) else null,
                    onFeedback = { sentiment ->
                        onToggleFeedback("doctor", msgKey, msg.text.take(60), sentiment)
                    }
                )
            }

            if (state.isStreamingAi) {
                item(key = "streaming_bubble") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.widthIn(max = 330.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Text("Gemini زنده در حال تحلیل...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            if (state.streamingAiText.isNotBlank()) {
                                Text(state.streamingAiText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        // Transparent AI Error Banner with One-Tap Offline Clinical Engine Fallback
        if (state.aiError != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = state.aiError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "بستن خطا", tint = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                    Button(
                        onClick = onRunOfflineFallback,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("offline_fallback_button")
                    ) {
                        Icon(Icons.Rounded.OfflineBolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("پاسخ فوری با موتور علمی آفلاین")
                    }
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("سوال تغذیه، افت قند یا غذا...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("doctor_chat_input"),
                shape = RoundedCornerShape(18.dp),
                maxLines = 3
            )
            FilledIconButton(
                onClick = {
                    val toSend = inputText.trim()
                    if (toSend.isNotBlank()) {
                        inputText = ""
                        onSend(toSend, false)
                    }
                },
                enabled = inputText.isNotBlank() && !state.isStreamingAi,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("doctor_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "ارسال پیام به پزشک")
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    sentiment: String?,
    onFeedback: (String) -> Unit
) {
    val isUser = message.role == "user"
    val badgeInfo: Pair<String, Color>? = when {
        isUser -> null
        message.source == "gemini" -> "Gemini زنده" to VioletRecovery
        message.source == "swap" -> "جایگزین غذا" to AmberEnergy
        message.source == "coach" -> "پیام مربی" to CyanHydration
        else -> "موتور علمی آفلاین" to EmeraldPrimary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 330.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 4.dp else 18.dp,
                bottomEnd = if (isUser) 18.dp else 4.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (badgeInfo != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeInfo.second.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = badgeInfo.first,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeInfo.second
                        )
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!isUser && message.source != "coach") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onFeedback("like") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ThumbUp,
                                contentDescription = "پاسخ مفید بود",
                                tint = if (sentiment == "like") EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onFeedback("dislike") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ThumbDown,
                                contentDescription = "پاسخ مناسب نبود",
                                tint = if (sentiment == "dislike") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodSwapperContent(
    state: MainUiState,
    onLearnCustomSwap: (String) -> Unit,
    getFeedback: (String, String) -> String?,
    onToggleFeedback: (String, String, String, String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val customKeys = remember(state.customSwaps) { state.customSwaps.map { it.swapKey }.toSet() }
    val results = remember(query, state.allSwapEntries) {
        val norm = com.example.domain.SportsCatalog.normalizeFa(query)
        if (norm.isBlank()) {
            state.allSwapEntries
        } else {
            state.allSwapEntries.filter { entry ->
                val nameNorm = com.example.domain.SportsCatalog.normalizeFa(entry.name)
                norm in nameNorm || entry.keywords.any { kw ->
                    val kwNorm = com.example.domain.SportsCatalog.normalizeFa(kw)
                    kwNorm in norm || norm in kwNorm
                }
            }
        }
    }
    val popularKeys = listOf("مرغ", "موز", "برنج", "تخم مرغ", "ماست", "جو دوسر", "بادام")

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("نام ماده غذایی را جستجو کنید (مثلاً: کینوا، آووکادو)...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جستجو")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("swap_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            popularKeys.forEach { kw ->
                AssistChip(
                    onClick = { query = kw },
                    label = { Text(kw) },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (query.isNotBlank() && results.isEmpty()) {
                item(key = "learn_new_swap") {
                    SportyCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "«$query» در دیتابیس ثابت پیدا نشد!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "دیتابیس خودگسترش‌شونده می‌تواند با Gemini جایگزین‌های دقیق و معادل ماکرو را تولید و برای همیشه در حافظه ابری شما ذخیره کند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onLearnCustomSwap(query) },
                                enabled = !state.isLearningSwap,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("learn_custom_swap_button")
                            ) {
                                if (state.isLearningSwap) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("در حال یادگیری از Gemini...")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("یادگیری و ذخیره جایگزین با Gemini")
                                }
                            }
                        }
                    }
                }
            }

            items(results, key = { it.key }) { entry ->
                SwapCatalogCard(
                    entry = entry,
                    isLearned = entry.key in customKeys,
                    getFeedback = getFeedback,
                    onToggleFeedback = onToggleFeedback
                )
            }
        }
    }
}

@Composable
private fun SwapCatalogCard(
    entry: SwapEntry,
    isLearned: Boolean,
    getFeedback: (String, String) -> String?,
    onToggleFeedback: (String, String, String, String) -> Unit
) {
    var expanded by remember { mutableStateOf(isLearned) }

    SportyCard(
        modifier = Modifier
            .clip(MaterialTheme.shapes.large)
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (isLearned) {
                                Surface(shape = RoundedCornerShape(6.dp), color = VioletRecovery.copy(alpha = 0.18f)) {
                                    Text(
                                        "خودآموز AI",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VioletRecovery,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(entry.macros, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Text(
                    text = if (expanded) "بستن" else "${entry.swaps.size} جایگزین",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(2.dp))
                entry.swaps.forEachIndexed { idx, opt ->
                    val sentiment = getFeedback("swap", opt.name)
                    val isLiked = sentiment == "like"
                    val isDisliked = sentiment == "dislike"
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = when {
                            isLiked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            isDisliked -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${idx + 1}. ${opt.name}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text(
                                    if (isDisliked) "نامطلوب (پیشنهاد نخواهد شد)" else opt.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDisliked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onToggleFeedback("swap", opt.name, opt.name, "like") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ThumbUp,
                                    contentDescription = "پسندیدن ${opt.name}",
                                    tint = if (isLiked) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onToggleFeedback("swap", opt.name, opt.name, "dislike") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ThumbDown,
                                    contentDescription = "عدم پسند ${opt.name}",
                                    tint = if (isDisliked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
