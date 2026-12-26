package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.GitHubRelease
import com.example.data.GitHubReleaseRepository
import com.example.data.GitHubReleaseUiState
import com.example.ui.components.toPersianDigits

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GitHubReleasesCategoryContent(
    savedRepoSlug: String,
    releaseState: GitHubReleaseUiState,
    onSaveAndCheck: (String) -> Unit,
    onCheckAgain: () -> Unit,
    onClearRepo: () -> Unit,
) {
    val context = LocalContext.current
    var repoInput by rememberSaveable(savedRepoSlug) { mutableStateOf(savedRepoSlug) }

    LaunchedEffect(savedRepoSlug) {
        if (savedRepoSlug.isNotBlank() && releaseState is GitHubReleaseUiState.Idle) {
            onCheckAgain()
        }
    }

    val openUrl: (String) -> Unit = { url ->
        openGitHubUrlSafely(context, url)
    }

    // Current version summary
    SettingsGroupSection(title = "نسخه فعلی") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "نسخه نصب‌شده: ${BuildConfig.VERSION_NAME.toPersianDigits()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            StatusPill(state = releaseState, hasRepo = savedRepoSlug.isNotBlank())
        }
    }

    // GitHub repository configuration
    SettingsGroupSection(title = "مخزن گیت‌هاب") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "نام مخزن گیت‌هاب (owner/repo) یا لینک کامل مخزن را وارد کنید تا نسخه‌های جدید مستقیماً از GitHub Releases بررسی شوند.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("owner/repo") },
                    placeholder = { Text(GitHubReleaseRepository.DEFAULT_REPO_SLUG) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSaveAndCheck(repoInput) },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_repo_input"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onSaveAndCheck(repoInput) },
                    enabled = releaseState !is GitHubReleaseUiState.Loading && repoInput.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("github_check_updates_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (savedRepoSlug.isBlank()) "ذخیره و بررسی" else "بررسی نسخه جدید",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (savedRepoSlug != GitHubReleaseRepository.DEFAULT_REPO_SLUG) {
                    IconButton(
                        onClick = {
                            repoInput = GitHubReleaseRepository.DEFAULT_REPO_SLUG
                            onClearRepo()
                        },
                        modifier = Modifier.testTag("github_clear_repo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "بازگشت به مخزن پیش‌فرض",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    // State result section
    when (releaseState) {
        GitHubReleaseUiState.Loading -> {
            SettingsGroupSection(title = "وضعیت بررسی") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp,
                    )
                    Text(
                        text = "در حال دریافت لیست نسخه‌ها از گیت‌هاب…",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        is GitHubReleaseUiState.Error -> {
            SettingsGroupSection(title = "وضعیت بررسی") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = releaseState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (savedRepoSlug.isNotBlank()) {
                        OutlinedButton(
                            onClick = onCheckAgain,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("github_retry_button"),
                        ) {
                            Text("تلاش مجدد")
                        }
                    }
                }
            }
        }
        is GitHubReleaseUiState.Success -> {
            val latest = releaseState.latestRelease
            if (releaseState.releases.isEmpty() || latest == null) {
                SettingsGroupSection(title = "وضعیت بررسی") {
                    Text(
                        text = "هنوز هیچ ریلیزی در این مخزن منتشر نشده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            } else {
                // Highlighted update card or up-to-date banner
                SettingsGroupSection(title = "نتیجه بررسی") {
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
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (releaseState.hasUpdate) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (releaseState.hasUpdate) {
                                        Icons.Rounded.NewReleases
                                    } else {
                                        Icons.Rounded.CheckCircle
                                    },
                                    contentDescription = null,
                                    tint = if (releaseState.hasUpdate) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (releaseState.hasUpdate) {
                                        "نسخه جدید منتشر شده: ${latest.tagName}"
                                    } else {
                                        "شما از آخرین نسخه استفاده می‌کنید"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                val dateText = GitHubReleaseRepository.formatIsoDateFa(latest.publishedAt)
                                val sub = buildString {
                                    append(latest.name)
                                    if (dateText.isNotEmpty()) {
                                        append(" • ")
                                        append(dateText)
                                    }
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (releaseState.hasUpdate) {
                            if (latest.body.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = latest.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                latest.apkAsset?.let { apk ->
                                    val sizeLabel = GitHubReleaseRepository.formatBytesFa(apk.sizeBytes)
                                    Button(
                                        onClick = { openUrl(apk.downloadUrl) },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("github_download_latest_apk_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDownload,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (sizeLabel.isNotEmpty()) "دانلود APK ($sizeLabel)" else "دانلود APK",
                                        )
                                    }
                                }
                                if (latest.htmlUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { openUrl(latest.htmlUrl) },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("مشاهده در گیت‌هاب")
                                    }
                                }
                            }
                        }
                    }
                }

                // Release history
                SettingsGroupSection(title = "تاریخچه نسخه‌ها") {
                    releaseState.releases.forEachIndexed { index, release ->
                        ReleaseHistoryRow(
                            release = release,
                            onOpenUrl = openUrl,
                        )
                        if (index < releaseState.releases.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                        }
                    }
                }
            }
        }
        GitHubReleaseUiState.NotConfigured,
        GitHubReleaseUiState.Idle,
        -> Unit
    }
}

@Composable
private fun StatusPill(
    state: GitHubReleaseUiState,
    hasRepo: Boolean,
) {
    val (label, container, content) = when {
        state is GitHubReleaseUiState.Loading -> Triple(
            "در حال بررسی",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        state is GitHubReleaseUiState.Success && state.hasUpdate -> Triple(
            "نسخه جدید",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        state is GitHubReleaseUiState.Success -> Triple(
            "به‌روز",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        state is GitHubReleaseUiState.Error -> Triple(
            "خطا",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
        !hasRepo -> Triple(
            "تنظیم‌نشده",
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> Triple(
            "آماده",
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = container,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReleaseHistoryRow(
    release: GitHubRelease,
    onOpenUrl: (String) -> Unit,
) {
    var expanded by remember(release.id) { mutableStateOf(false) }
    val dateText = remember(release.publishedAt) {
        GitHubReleaseRepository.formatIsoDateFa(release.publishedAt)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("github_release_row_${release.tagName}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = release.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (release.isPrerelease) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "آزمایشی",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = buildString {
                        append(release.tagName)
                        if (dateText.isNotEmpty()) {
                            append(" • ")
                            append(dateText)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "بستن جزئیات" else "نمایش جزئیات",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (release.body.isNotBlank()) {
                    Text(
                        text = release.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "یادداشتی برای این نسخه ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    release.apkAsset?.let { apk ->
                        val sizeText = GitHubReleaseRepository.formatBytesFa(apk.sizeBytes)
                        TextButton(onClick = { onOpenUrl(apk.downloadUrl) }) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (sizeText.isNotEmpty()) "دانلود APK ($sizeText)" else "دانلود APK")
                        }
                    }
                    if (release.htmlUrl.isNotBlank()) {
                        TextButton(onClick = { onOpenUrl(release.htmlUrl) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("صفحه ریلیز")
                        }
                    }
                }
            }
        }
    }
}

private fun openGitHubUrlSafely(context: Context, rawUrl: String) {
    if (!GitHubReleaseRepository.isSafeGitHubUrl(rawUrl)) {
        Toast.makeText(context, "آدرس لینک نامعتبر است.", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "مرورگری برای باز کردن لینک پیدا نشد.", Toast.LENGTH_SHORT).show()
    }
}
