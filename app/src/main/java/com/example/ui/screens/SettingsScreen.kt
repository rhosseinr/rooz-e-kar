package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppColorPalette
import com.example.data.AppFontFamily
import com.example.data.AppThemeMode
import com.example.data.GitHubReleaseUiState
import com.example.data.SmartListType
import com.example.data.ThemeSettings
import com.example.notifications.ReminderScheduler
import com.example.ui.components.toPersianDigits

private enum class SettingsPage(val titleFa: String) {
    HUB("تنظیمات"),
    ACCOUNT("حساب کاربری و همگام‌سازی"),
    APPEARANCE("نمایش و تم"),
    HOME_LAYOUT("صفحه اصلی و چیدمان"),
    NOTIFICATIONS("اعلان‌ها و یادآورها"),
    UPDATES("به‌روزرسانی و نسخه‌ها"),
    ABOUT("درباره روزکار"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    displayName: String,
    email: String,
    isGuest: Boolean,
    settings: ThemeSettings,
    onBack: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectPalette: (AppColorPalette) -> Unit,
    onToggleAmoledDark: (Boolean) -> Unit,
    onSelectFontFamily: (AppFontFamily) -> Unit,
    onToggleGridView: (Boolean) -> Unit,
    onToggleSmartListVisible: (SmartListType, Boolean) -> Unit,
    onResetSmartLists: () -> Unit,
    githubRepoSlug: String,
    githubReleaseState: GitHubReleaseUiState,
    onSaveAndCheckGitHubRepo: (String) -> Unit,
    onCheckGitHubUpdates: () -> Unit,
    onClearGitHubRepo: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var currentPage by rememberSaveable { mutableStateOf(SettingsPage.HUB) }

    val handleBack: () -> Unit = {
        if (currentPage == SettingsPage.HUB) {
            onBack()
        } else {
            currentPage = SettingsPage.HUB
        }
    }
    BackHandler(onBack = handleBack)

    val context = LocalContext.current
    var hasNotifPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val enteringSub = targetState != SettingsPage.HUB
                (fadeIn() + slideInHorizontally { fullWidth ->
                    if (enteringSub) -fullWidth / 6 else fullWidth / 6
                }) togetherWith (fadeOut() + slideOutHorizontally { fullWidth ->
                    if (enteringSub) fullWidth / 6 else -fullWidth / 6
                })
            },
            label = "settingsPageTransition",
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (page == SettingsPage.HUB) {
                            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (page == SettingsPage.HUB) {
                    LargeTopAppBar(
                        title = {
                            Text(
                                text = page.titleFa,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = handleBack,
                                modifier = Modifier.testTag("settings_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "بازگشت",
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        scrollBehavior = scrollBehavior,
                        windowInsets = WindowInsets.statusBars,
                    )
                } else {
                    TopAppBar(
                        title = {
                            Text(
                                text = page.titleFa,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = handleBack,
                                modifier = Modifier.testTag("settings_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "بازگشت",
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                        windowInsets = WindowInsets.statusBars,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp)
                            .padding(top = 6.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        when (page) {
                            SettingsPage.HUB -> SettingsHubContent(
                                displayName = displayName,
                                email = email,
                                isGuest = isGuest,
                                settings = settings,
                                hasNotifPermission = hasNotifPermission,
                                githubRepoSlug = githubRepoSlug,
                                githubReleaseState = githubReleaseState,
                                onOpenPage = { currentPage = it },
                            )
                            SettingsPage.ACCOUNT -> AccountCategoryContent(
                                displayName = displayName,
                                email = email,
                                isGuest = isGuest,
                                onSignInClick = onSignInClick,
                                onSignOutClick = onSignOutClick,
                            )
                            SettingsPage.APPEARANCE -> AppearanceCategoryContent(
                                settings = settings,
                                onSelectThemeMode = onSelectThemeMode,
                                onToggleDynamicColor = onToggleDynamicColor,
                                onSelectPalette = onSelectPalette,
                                onToggleAmoledDark = onToggleAmoledDark,
                                onSelectFontFamily = onSelectFontFamily,
                            )
                            SettingsPage.HOME_LAYOUT -> HomeLayoutCategoryContent(
                                settings = settings,
                                onToggleGridView = onToggleGridView,
                                onToggleSmartListVisible = onToggleSmartListVisible,
                                onResetSmartLists = onResetSmartLists,
                            )
                            SettingsPage.NOTIFICATIONS -> NotificationsCategoryContent(
                                hasNotifPermission = hasNotifPermission,
                                onRequestPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onOpenSystemSettings = {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                    context.startActivity(intent)
                                },
                            )
                            SettingsPage.UPDATES -> GitHubReleasesCategoryContent(
                                savedRepoSlug = githubRepoSlug,
                                releaseState = githubReleaseState,
                                onSaveAndCheck = onSaveAndCheckGitHubRepo,
                                onCheckAgain = onCheckGitHubUpdates,
                                onClearRepo = onClearGitHubRepo,
                            )
                            SettingsPage.ABOUT -> AboutCategoryContent(isGuest = isGuest)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHubContent(
    displayName: String,
    email: String,
    isGuest: Boolean,
    settings: ThemeSettings,
    hasNotifPermission: Boolean,
    githubRepoSlug: String,
    githubReleaseState: GitHubReleaseUiState,
    onOpenPage: (SettingsPage) -> Unit,
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val visibleSmartCount = remember(settings.hiddenSmartListKeys) {
        SmartListType.entries.count { settings.isSmartListVisible(it) }
    }
    val appearanceSummary = remember(settings, supportsDynamicColor) {
        val colorLabel = if (supportsDynamicColor && settings.dynamicColor) {
            "رنگ پویا"
        } else {
            settings.palette.labelFa
        }
        "${settings.themeMode.labelFa} • $colorLabel • ${settings.fontFamily.labelFa}"
    }
    val homeSummary = remember(visibleSmartCount, settings.isGridView) {
        val layout = if (settings.isGridView) "شبکه‌ای" else "فهرستی"
        "${visibleSmartCount.toPersianDigits()} از ${SmartListType.entries.size.toPersianDigits()} فهرست • $layout"
    }

    // Account Banner (Modern Android Settings style)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable { onOpenPage(SettingsPage.ACCOUNT) }
            .testTag("settings_cat_account"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isGuest) "م" else (displayName.firstOrNull()?.toString() ?: "ر"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isGuest) "حساب مهمان (آفلاین)" else displayName.ifBlank { "کاربر روزکار" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isGuest) "برای همگام‌سازی با گوگل وارد شوید" else email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    // Group 1: Personalization
    SettingsGroupSection(title = "شخصی‌سازی") {
        SettingsCategoryRow(
            icon = Icons.Rounded.Palette,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            title = "نمایش و تم",
            subtitle = appearanceSummary,
            onClick = { onOpenPage(SettingsPage.APPEARANCE) },
            testTag = "settings_cat_appearance",
        )
        HorizontalDivider(
            modifier = Modifier.padding(start = 70.dp, end = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )
        SettingsCategoryRow(
            icon = Icons.Rounded.DashboardCustomize,
            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
            title = "صفحه اصلی و چیدمان",
            subtitle = homeSummary,
            onClick = { onOpenPage(SettingsPage.HOME_LAYOUT) },
            testTag = "settings_cat_home_layout",
        )
    }

    // Group 2: Alerts & Reminders
    SettingsGroupSection(title = "اعلان‌ها") {
        SettingsCategoryRow(
            icon = Icons.Rounded.Notifications,
            iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
            title = "اعلان‌ها و یادآورها",
            subtitle = if (hasNotifPermission) "فعال — هشدار سررسید روشن است" else "غیرفعال — برای دریافت یادآور تنظیم کنید",
            onClick = { onOpenPage(SettingsPage.NOTIFICATIONS) },
            testTag = "settings_cat_notifications",
        )
    }

    // Group 3: App Info
    SettingsGroupSection(title = "برنامه") {
        val updatesSubtitle = when {
            githubReleaseState is GitHubReleaseUiState.Success && githubReleaseState.hasUpdate ->
                "نسخه جدید در گیت‌هاب موجود است"
            githubReleaseState is GitHubReleaseUiState.Success ->
                "نسخه ${BuildConfig.VERSION_NAME.toPersianDigits()} • به‌روز است"
            githubRepoSlug.isNotBlank() -> githubRepoSlug
            else -> "بررسی و دانلود نسخه‌ها از GitHub Releases"
        }
        SettingsCategoryRow(
            icon = Icons.Rounded.SystemUpdate,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            title = "به‌روزرسانی و نسخه‌ها",
            subtitle = updatesSubtitle,
            onClick = { onOpenPage(SettingsPage.UPDATES) },
            testTag = "settings_cat_updates",
        )
        HorizontalDivider(
            modifier = Modifier.padding(start = 70.dp, end = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )
        SettingsCategoryRow(
            icon = Icons.Rounded.Info,
            iconContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
            title = "درباره روزکار",
            subtitle = "نسخه ${BuildConfig.VERSION_NAME.toPersianDigits()} • راهنما و جزئیات ذخیره‌سازی",
            onClick = { onOpenPage(SettingsPage.ABOUT) },
            testTag = "settings_cat_about",
        )
    }
}

@Composable
private fun AccountCategoryContent(
    displayName: String,
    email: String,
    isGuest: Boolean,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
) {
    SettingsGroupSection(title = "وضعیت حساب") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isGuest) "م" else (displayName.firstOrNull()?.toString() ?: "ر"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGuest) "حالت بدون حساب (آفلاین)" else displayName.ifBlank { "کاربر روزکار" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (isGuest) "کارها فقط روی این دستگاه ذخیره می‌شوند" else email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isGuest) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (isGuest) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = if (isGuest) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isGuest) {
                            "همگام‌سازی ابری و لیست‌های اشتراکی غیرفعال است."
                        } else {
                            "همگام‌سازی لحظه‌ای با حساب گوگل فعال است."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (isGuest) {
                Button(
                    onClick = onSignInClick,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ورود با حساب گوگل و همگام‌سازی")
                }
            } else {
                OutlinedButton(
                    onClick = onSignOutClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("خروج از حساب")
                }
            }
        }
    }
}

@Composable
private fun NotificationsCategoryContent(
    hasNotifPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    SettingsGroupSection(title = "وضعیت اعلان‌ها") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasNotifPermission) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (hasNotifPermission) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                        tint = if (hasNotifPermission) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasNotifPermission) "اعلان‌های یادآور فعال هستند" else "اعلان‌ها غیرفعال هستند",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (hasNotifPermission) {
                            "برای کارهایی که ساعت یادآور دارند، اعلان به‌موقع نمایش داده می‌شود."
                        } else {
                            "برای دریافت هشدار سررسید کارها، مجوز اعلان را فعال کنید."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Button(
                    onClick = onRequestPermission,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("فعال‌سازی اعلان‌ها")
                }
            }
            OutlinedButton(
                onClick = onOpenSystemSettings,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("مدیریت اعلان در تنظیمات سیستم")
            }
        }
    }
}

@Composable
private fun AboutCategoryContent(
    isGuest: Boolean,
) {
    SettingsGroupSection(title = "مشخصات برنامه") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(26.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "نسخه ${BuildConfig.VERSION_NAME.toPersianDigits()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Text(
                text = if (isGuest) {
                    "حالت ذخیره‌سازی: حافظه محلی دستگاه"
                } else {
                    "حالت ذخیره‌سازی: همگام‌سازی ابری امن"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    SettingsGroupSection(title = "راهنمای سریع") {
        SettingsInfoRow(
            icon = Icons.Rounded.TouchApp,
            title = "باز کردن منوی جانبی",
            subtitle = "روی نام کاربری بالای صفحه اصلی بزنید یا از لبه صفحه بکشید.",
        )
        HorizontalDivider(
            modifier = Modifier.padding(start = 70.dp, end = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )
        SettingsInfoRow(
            icon = Icons.Rounded.Swipe,
            title = "حرکات سریع روی کارها",
            subtitle = "برای انجام‌شده کردن یا آرشیو سریع، کارت هر کار را به چپ یا راست بکشید.",
        )
    }
}

@Composable
internal fun SettingsGroupSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content,
            )
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun SettingsSwitchRow(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
