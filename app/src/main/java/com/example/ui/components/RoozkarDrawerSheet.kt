package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DEFAULT_TASKS_LIST_ID
import com.example.data.ListDestination
import com.example.data.SmartListType
import com.example.data.ThemeSettings
import com.example.data.TodoTask

@Composable
fun RoozkarDrawerSheet(
    displayName: String,
    email: String,
    isGuest: Boolean,
    tasks: List<TodoTask>,
    themeSettings: ThemeSettings,
    selectedDestination: ListDestination?,
    onSelectDestination: (ListDestination) -> Unit,
    onOpenSearch: () -> Unit,
    onCreateList: () -> Unit,
    onJoinSharedList: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalDrawerSheet(
        modifier = modifier.width(308.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        drawerTonalElevation = 1.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            // Google-style App Brand & User Profile Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(20.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isGuest) "م" else (displayName.firstOrNull()?.toString() ?: "ر"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGuest) "حالت بدون حساب" else displayName.ifBlank { "کاربر روزکار" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isGuest) "ذخیره محلی روی دستگاه" else email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Visible Smart Lists Section
            val visibleSmartTypes = SmartListType.entries.filter { themeSettings.isSmartListVisible(it) }
            visibleSmartTypes.forEach { type ->
                val dest = ListDestination.Smart(type)
                val count = when (type) {
                    SmartListType.MY_DAY -> tasks.count { !it.archived && !it.completed && it.myDay }
                    SmartListType.IMPORTANT -> tasks.count { !it.archived && !it.completed && it.important }
                    SmartListType.PLANNED -> tasks.count { !it.archived && !it.completed && it.dueDateEpochMs != null }
                    SmartListType.ALL -> tasks.count { !it.archived && !it.completed }
                    SmartListType.COMPLETED -> tasks.count { !it.archived && it.completed }
                    SmartListType.ARCHIVE -> tasks.count { it.archived }
                    SmartListType.TASKS -> tasks.count { !it.archived && !it.completed && it.listId == DEFAULT_TASKS_LIST_ID }
                }
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = type.titleFa,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = type.toVector(),
                            contentDescription = null,
                            tint = type.toColor(),
                        )
                    },
                    badge = {
                        if (count > 0) {
                            Text(
                                text = count.toPersianDigits(),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    },
                    selected = selectedDestination == dest,
                    onClick = { onSelectDestination(dest) },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_smart_${type.routeKey}"),
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Actions Section
            NavigationDrawerItem(
                label = { Text("جست‌وجو") },
                icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                selected = false,
                onClick = onOpenSearch,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_search_button"),
            )
            NavigationDrawerItem(
                label = { Text("لیست جدید") },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                selected = false,
                onClick = onCreateList,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_new_list_button"),
            )
            NavigationDrawerItem(
                label = { Text("عضویت در لیست اشتراکی") },
                icon = { Icon(Icons.Rounded.GroupAdd, contentDescription = null) },
                selected = false,
                onClick = onJoinSharedList,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_join_shared_button"),
            )

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Statistics & Settings (Google-app drawer destinations)
            NavigationDrawerItem(
                label = { Text("آمار و نمودار") },
                icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                selected = false,
                onClick = onOpenStatistics,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_statistics_button"),
            )
            NavigationDrawerItem(
                label = {
                    Text(
                        text = "تنظیمات",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                selected = false,
                onClick = onOpenSettings,
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
                    .testTag("drawer_settings_button"),
            )

            if (isGuest) {
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = "ورود با حساب گوگل",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Login,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    selected = false,
                    onClick = onSignInClick,
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_sign_in_button"),
                )
            } else {
                NavigationDrawerItem(
                    label = {
                        Text(
                            text = "خروج از حساب",
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    selected = false,
                    onClick = onSignOutClick,
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .testTag("drawer_sign_out_button"),
                )
            }
        }
    }
}
