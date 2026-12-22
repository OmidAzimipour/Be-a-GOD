package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CoachLink
import com.example.ui.MainUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SportyCard
import com.example.ui.theme.CyanHydration
import com.example.ui.theme.EmeraldPrimary

@Composable
fun ProfileCoachScreen(
    state: MainUiState,
    userEmail: String,
    onToggleTheme: () -> Unit,
    onEditProfile: () -> Unit,
    onToggleCoachMode: () -> Unit,
    onLinkToCoach: (String) -> Unit,
    onSyncSelfCoach: () -> Unit,
    onSendCoachMessage: (CoachLink, String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var coachUidInput by remember(state.profile.coachUid) { mutableStateOf(state.profile.coachUid) }
    var activeMessageTarget by remember { mutableStateOf<CoachLink?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    val plan = state.clinicalPlan

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_coach_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "پروفایل و پنل مربیگری",
                subtitle = userEmail.ifBlank { "حساب متصل گوگل" }
            )
        }

        // Athlete Header Card
        item {
            SportyCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(state.profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(state.profile.sportName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        if (state.profile.hybridSport && state.profile.hybridSummary.isNotBlank()) {
                            Text(state.profile.hybridSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        Text("${state.profile.currentWeight}kg ← هدف ${state.profile.targetWeight}kg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "ویرایش پرونده بالینی")
                    }
                }
            }
        }

        // Scientific Passport (4-Reference Specs)
        item {
            SportyCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("گذرنامه علمی تغذیه (۴ مرجع)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    PassportRow("BMR پایه (Mifflin-St Jeor)", "${plan.bmr} kcal")
                    PassportRow("TDEE کل روزانه", "${plan.tdee} kcal")
                    PassportRow("کالری هدف", "${plan.calories} kcal")
                    PassportRow("پروتئین / آستانه لوسین هر وعده", "${plan.protein}g / ${plan.proteinPerMeal}g")
                    PassportRow("کازئین قبل خواب (Casein)", "${plan.bedtimeCaseinGrams}g")
                    PassportRow("فیبر (هرم هلمز)", "${plan.fiberGrams}g در روز")
                    PassportRow("میوه و سبزی روزانه", "${plan.fruitServings} واحد میوه • ${plan.vegServings} واحد سبزی")
                    PassportRow("آب هدف / فاصله وعده (LEAP)", "${plan.waterLiters}L / هر ${plan.mealSpacingHours} ساعت")
                    PassportRow("ریفید", plan.refeedProtocol)
                    PassportRow("دایت‌بریک", plan.dietBreakProtocol)
                }
            }
        }

        // Appearance Switch
        item {
            SportyCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            if (state.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("حالت تاریک اسپرت", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("سوئیچ سریع شب و روز", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = state.darkTheme,
                        onCheckedChange = { onToggleTheme() },
                        modifier = Modifier.testTag("profile_theme_switch")
                    )
                }
            }
        }

        // Coach UID Sharing & Athlete->Coach Link
        item {
            SportyCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = CyanHydration)
                        Text("اتصال شاگرد و مربی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("شناسه اختصاصی شما (برای اشتراک با مربی):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = state.userId.take(22) + if (state.userId.length > 22) "..." else "",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(state.userId))
                                    onShowMessage("شناسه کاربری کپی شد.")
                                },
                                modifier = Modifier.testTag("copy_uid_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی شناسه کاربری", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = coachUidInput,
                        onValueChange = { coachUidInput = it },
                        label = { Text("شناسه مربی (Coach UID)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("coach_uid_input"),
                        shape = MaterialTheme.shapes.medium
                    )
                    Button(
                        onClick = { onLinkToCoach(coachUidInput) },
                        enabled = coachUidInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("link_coach_button")
                    ) {
                        Text("اتصال زنده به مربی")
                    }
                }
            }
        }

        // Coach Dashboard Mode Toggle
        item {
            SportyCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حالت پنل مربیگری (Coach Panel)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("مشاهده زنده نمره سلامت، آب و وعده‌های شاگردان متصل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.profile.coachMode,
                            onCheckedChange = { onToggleCoachMode() },
                            modifier = Modifier.testTag("coach_mode_switch")
                        )
                    }
                    if (state.profile.coachMode) {
                        OutlinedButton(
                            onClick = onSyncSelfCoach,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sync_self_coach_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("همگام‌سازی کارت زنده من در پنل مربی")
                        }
                    }
                }
            }
        }

        if (state.profile.coachMode) {
            if (state.coachLinks.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "هنوز شاگردی متصل نشده است. شناسه خود را با شاگرد به اشتراک بگذارید یا دکمه همگام‌سازی کارت زنده خودتان را لمس کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.coachLinks, key = { it.id }) { link ->
                    CoachAthleteCard(link = link, onSendMessageClick = { activeMessageTarget = link })
                }
            }
        }

        // Privacy Policy & Medical Disclaimer (Google Play compliance)
        item {
            SportyCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("حریم خصوصی و سلب مسئولیت پزشکی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "اطلاعات سلامتی و تغذیه شما صرفاً برای حساب گوگل خودتان در Firebase ذخیره می‌شود. بخش «پزشک هوشمند» ابزار راهنمای تغذیه ورزشی است و جایگزین تشخیص یا درمان پزشک نیست.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("privacy_policy_button")
                    ) {
                        Text("مشاهده متن کامل حریم خصوصی و شرایط")
                    }
                }
            }
        }

        // Sign Out & Permanent Account Deletion
        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                enabled = !state.isDeletingAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "خروج از حساب")
                Spacer(modifier = Modifier.width(8.dp))
                Text("خروج از حساب گوگل", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showDeleteAccountDialog = true },
                enabled = !state.isDeletingAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("delete_account_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
            ) {
                if (state.isDeletingAccount) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("در حال حذف کامل حساب و داده‌ها...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = "حذف دائم حساب کاربری")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("حذف دائم حساب و تمام اطلاعات", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("حریم خصوصی و سلب مسئولیت پزشکی", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• داده‌های جمع‌آوری‌شده: نام، ایمیل حساب گوگل، مشخصات فیزیکی (سن، قد، وزن)، برنامه ورزشی، گزارش آب و وعده‌ها، یادداشت وزن و بازخوردهای غذایی.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• محل ذخیره و امنیت: داده‌ها با دسترسی اختصاصی هر کاربر در Firebase Cloud Firestore و با رمزنگاری استاندارد ارتباطی ذخیره می‌شوند و به هیچ شرکت تبلیغاتی فروخته نمی‌شوند.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• پردازش هوشمند: متن سوالات بخش پزشک هوشمند و درخواست‌های یادگیری غذا/رشته ورزشی برای تولید پاسخ به سرویس Firebase AI Logic (Gemini) ارسال می‌شود.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• حذف کامل داده: هر زمان می‌توانید از دکمه «حذف دائم حساب و تمام اطلاعات» در همین صفحه استفاده کنید تا تمام سوابق ابری و حساب کاربری شما پاک شود.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• سلب مسئولیت پزشکی: این برنامه جایگزین مشاوره، تشخیص یا درمان پزشک نیست. در صورت داشتن بیماری زمینه‌ای، دیابت، بارداری یا علائم حاد، با پزشک متخصص مشورت کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) {
                    Text("متوجه شدم")
                }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("حذف دائم حساب و تمام اطلاعات؟", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "با تأیید، پروفایل، تاریخچه وعده‌ها و آب، روند وزن، لیست خرید، پیام‌ها، غذاها و رشته‌های خودآموز، بازخوردها و لینک مربیگری شما به‌صورت دائمی از سرور حذف می‌شوند و این عملیات غیرقابل بازگشت است.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("بله، همه را حذف کن")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    activeMessageTarget?.let { target ->
        var msgText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activeMessageTarget = null },
            title = { Text("پیام مربی به ${target.athleteName}", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = msgText,
                    onValueChange = { msgText = it },
                    label = { Text("متن راهنمایی یا یادآوری") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (msgText.isNotBlank()) {
                            onSendCoachMessage(target, msgText)
                            activeMessageTarget = null
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ارسال")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeMessageTarget = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun PassportRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.55f))
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.45f))
        }
    }
}

@Composable
private fun CoachAthleteCard(link: CoachLink, onSendMessageClick: () -> Unit) {
    SportyCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(link.athleteName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(link.sportName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(shape = RoundedCornerShape(10.dp), color = EmeraldPrimary.copy(alpha = 0.16f)) {
                    Text(
                        "${link.healthScore}/100",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                }
            }
            Text(
                "وزن: ${link.currentWeight}kg ← ${link.targetWeight}kg • هدف: ${link.targetCalories} kcal • پروتئین: ${link.targetProtein}g",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "امروز: ${link.todayEatenCount} وعده • آب: ${link.todayWater}/${link.targetWaterCups} لیوان",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (link.lastCoachMessage.isNotBlank()) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                    Text("آخرین پیام: ${link.lastCoachMessage}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                }
            }
            OutlinedButton(onClick = onSendMessageClick, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ارسال یادآوری مربی")
            }
        }
    }
}
