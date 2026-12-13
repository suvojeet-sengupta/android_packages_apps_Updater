/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package net.pixelos.ota.ui

import android.content.Intent
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.net.toUri
import com.android.settingslib.spa.debug.UiModePreviews
import com.android.settingslib.spa.framework.theme.SettingsTheme
import net.pixelos.ota.R
import net.pixelos.ota.data.ChangelogState
import net.pixelos.ota.data.RomInfo
import net.pixelos.ota.deviceinfo.DeviceInfoUtils
import net.pixelos.ota.updates.action.UpdateAction
import net.pixelos.ota.updates.action.UpdateActionType
import net.pixelos.ota.updates.state.ProgressState
import net.pixelos.ota.updates.state.UpdateItemState
import net.pixelos.ota.util.StringUtil
import java.util.Date

private val ContentMaxWidth = 560.dp
private val HorizontalPadding = 24.dp
private val IconSize = 48.dp
private val ButtonHeight = 56.dp
private val CardCornerRadius = 24.dp
private val CardPadding = 20.dp
// Keeps the sheet below the status bar on small screens; longer logs scroll.
private val ChangelogSheetMaxHeight = 520.dp

@Composable
fun SystemUpdateScreen(
    headline: String,
    supportingText: String?,
    supportingTextIsError: Boolean = false,
    isBusy: Boolean,
    canCheckForUpdates: Boolean,
    showDeviceInfo: Boolean,
    lastCheckedTimestamp: Long,
    onBackClick: () -> Unit,
    onCheckClick: () -> Unit,
    onLocalUpdateClick: () -> Unit,
    onPreferencesClick: () -> Unit,
    modifier: Modifier = Modifier,
    updateItem: UpdateItemState? = null,
    changelogState: ChangelogState = ChangelogState.Idle,
    romInfo: RomInfo = RomInfo(),
    onUpdateAction: (UpdateAction) -> Unit = {},
) {
    // The bottom bar only offers a check while no update is displayed.
    val showCheckButton = !isBusy && updateItem == null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            SystemUpdateTopBar(
                onBackClick = onBackClick,
                showCheckAction = !showCheckButton,
                canCheckForUpdates = canCheckForUpdates,
                onCheckClick = onCheckClick,
                onLocalUpdateClick = onLocalUpdateClick,
                onPreferencesClick = onPreferencesClick,
                updateOverflowActions = updateItem?.actions?.overflow ?: emptyList(),
                onUpdateAction = onUpdateAction,
            )
        },
        bottomBar = {
            if (showCheckButton) {
                CheckForUpdateButton(
                    enabled = canCheckForUpdates,
                    onClick = onCheckClick,
                )
            } else if (!isBusy && updateItem != null) {
                UpdateActionButtons(
                    item = updateItem,
                    onAction = onUpdateAction,
                )
            }
        },
    ) { paddingValues ->
        if (isBusy) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(modifier = Modifier.widthIn(max = ContentMaxWidth)) {
                    ScreenHeader(headline)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    UpdateCheckAnimation()
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.widthIn(max = ContentMaxWidth)) {
                ScreenHeader(headline)

                supportingText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (supportingTextIsError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(
                            start = HorizontalPadding,
                            top = 32.dp,
                            end = HorizontalPadding,
                        ),
                    )
                }

                if (showDeviceInfo) {
                    DeviceInfoText(
                        modifier = Modifier.padding(
                            start = HorizontalPadding,
                            top = 32.dp,
                            end = HorizontalPadding,
                        ),
                    )
                }

                if (lastCheckedTimestamp > 0) {
                    LastCheckedText(
                        timestampMillis = lastCheckedTimestamp,
                        modifier = Modifier.padding(
                            start = HorizontalPadding,
                            top = 24.dp,
                            end = HorizontalPadding,
                        ),
                    )
                }

                updateItem?.let { item ->
                    UpdateDetails(
                        item = item,
                        changelogState = changelogState,
                        modifier = Modifier.padding(
                            start = HorizontalPadding,
                            top = 32.dp,
                            end = HorizontalPadding,
                        ),
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Up to date: still show what the latest build changed.
                if (updateItem == null && changelogState is ChangelogState.Loaded &&
                    changelogState.markdown.isNotEmpty()
                ) {
                    LatestChanges(
                        markdown = changelogState.markdown,
                        modifier = Modifier.padding(
                            start = HorizontalPadding,
                            top = 32.dp,
                            end = HorizontalPadding,
                        ),
                    )
                }

                RomInfoCard(
                    info = romInfo,
                    modifier = Modifier.padding(
                        start = HorizontalPadding,
                        top = 32.dp,
                        end = HorizontalPadding,
                        bottom = 24.dp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun UpdateDetails(
    item: UpdateItemState,
    changelogState: ChangelogState,
    modifier: Modifier = Modifier,
) {
    var showChangelog by remember { mutableStateOf(false) }
    val changelogMarkdown = (changelogState as? ChangelogState.Loaded)
        ?.markdown
        ?.takeIf { it.isNotEmpty() }
    val buildLabel = "${item.buildVersion} • ${item.buildDate}"
    val showsInstallInfo = item.progress == null &&
            item.actions.primary.type in setOf(
        UpdateActionType.START_DOWNLOAD,
        UpdateActionType.START_INSTALL,
    )

    // One card per offered update, styled like the ROM info card below it.
    // The changelog sits behind a button so a long one doesn't push the
    // update details and actions off the screen.
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(CardPadding)) {
            item.progress?.let { progress ->
                UpdateProgress(progress)
                Spacer(modifier = Modifier.height(20.dp))
            }

            Text(
                text = buildLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (showsInstallInfo && item.fileSize.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.list_update_size, item.fileSize),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            when (changelogState) {
                ChangelogState.Idle -> Unit
                ChangelogState.Loading ->
                    ChangelogStatusText(stringResource(R.string.changelog_loading))
                ChangelogState.Error -> ChangelogStatusText(
                    text = stringResource(R.string.changelog_failed),
                    isError = true,
                )
                is ChangelogState.Loaded -> if (changelogMarkdown == null) {
                    ChangelogStatusText(stringResource(R.string.changelog_empty))
                } else {
                    ChangelogButton(
                        onClick = { showChangelog = true },
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }

            if (showsInstallInfo) {
                Row(
                    modifier = Modifier.padding(top = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.metered_warning_footnote),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }

    if (showChangelog && changelogMarkdown != null) {
        ChangelogBottomSheet(
            subtitle = buildLabel,
            markdown = changelogMarkdown,
            onDismiss = { showChangelog = false },
        )
    }
}

@Composable
private fun LatestChanges(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    var showChangelog by remember { mutableStateOf(false) }
    val title = stringResource(R.string.changelog_latest_title)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(CardPadding)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            ChangelogButton(
                onClick = { showChangelog = true },
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }

    if (showChangelog) {
        ChangelogBottomSheet(
            subtitle = title,
            markdown = markdown,
            onDismiss = { showChangelog = false },
        )
    }
}

@Composable
private fun ChangelogStatusText(
    text: String,
    isError: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.padding(top = 12.dp),
    )
}

@Composable
private fun ChangelogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    ) {
        Icon(
            imageVector = Icons.Outlined.Description,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.changelog_view))
    }
}

/** The full changelog, opened from [ChangelogButton] and scrolled on its own. */
@Composable
private fun ChangelogBottomSheet(
    subtitle: String,
    markdown: String,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = HorizontalPadding, end = HorizontalPadding, bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.changelog_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = DisplaySmallEmphasizedFontFamily,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
            )
            Column(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .heightIn(max = ChangelogSheetMaxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                MarkdownText(
                    markdown = markdown,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * The installed build, the kernel and what the maintainer publishes in the
 * feed's info file: their name, a donation button, links and a notice.
 */
@Composable
private fun RomInfoCard(
    info: RomInfo,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
    // ro.custom.version is the full build name, date included.
    val installedBuild = DeviceInfoUtils.buildVersion
    val kernel = remember { System.getProperty("os.version").orEmpty() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(CardPadding)) {
            if (info.maintainer.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    val maintainerText = stringResource(
                        R.string.rom_info_maintained_by, info.maintainer,
                    )
                    if (info.maintainerUrl.isNotBlank()) {
                        TextButton(onClick = { openUrl(info.maintainerUrl) }) {
                            Text(
                                text = maintainerText,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    } else {
                        Text(
                            text = maintainerText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }

            if (info.notice.isNotBlank()) {
                MarkdownText(
                    markdown = info.notice,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            if (installedBuild.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.rom_info_installed_build, installedBuild),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            if (kernel.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.rom_info_kernel, kernel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (info.donateUrl.isNotBlank()) {
                FilledTonalButton(
                    onClick = { openUrl(info.donateUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.rom_info_donate))
                }
            }

            info.links.forEach { link ->
                TextButton(
                    onClick = { openUrl(link.url) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = link.title,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.UpdateProgress(progress: ProgressState) {
    when (progress) {
        is ProgressState.Determinate -> {
            LinearWavyProgressIndicator(
                progress = { progress.percent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 32.dp),
            )
            val caption = listOf(progress.downloadedSize, progress.eta)
                .filter { it.isNotEmpty() }
                .joinToString(" • ")
            if (caption.isNotEmpty()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 12.dp),
                )
            }
        }

        ProgressState.Indeterminate -> {
            LinearWavyProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 32.dp),
            )
            Text(
                text = stringResource(R.string.downloading_installing_caption),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun UpdateActionButtons(
    item: UpdateItemState,
    onAction: (UpdateAction) -> Unit,
) {
    val context = LocalContext.current
    val primary = item.actions.primary
    val primaryLabel = when (primary.type) {
        UpdateActionType.START_DOWNLOAD -> stringResource(R.string.action_download_install)
        else -> primary.type.title(context)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp, top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item.actions.secondary?.let { secondary ->
            TextButton(
                onClick = { onAction(secondary) },
                enabled = secondary.enabled,
            ) {
                Text(secondary.type.title(context))
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        Button(
            onClick = { onAction(primary) },
            enabled = primary.enabled,
            modifier = Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth()
                .height(ButtonHeight),
            shape = RoundedCornerShape(ButtonHeight / 2),
        ) {
            Text(
                text = primaryLabel,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun ScreenHeader(headline: String) {
    Text(
        text = headline,
        style = MaterialTheme.typography.displaySmall,
        fontFamily = DisplaySmallEmphasizedFontFamily,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(
            start = HorizontalPadding,
            top = 20.dp,
            end = HorizontalPadding,
        ),
    )
}

@Composable
private fun SystemUpdateTopBar(
    onBackClick: () -> Unit,
    showCheckAction: Boolean,
    canCheckForUpdates: Boolean,
    onCheckClick: () -> Unit,
    onLocalUpdateClick: () -> Unit,
    onPreferencesClick: () -> Unit,
    updateOverflowActions: List<UpdateAction> = emptyList(),
    onUpdateAction: (UpdateAction) -> Unit = {},
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = HorizontalPadding, vertical = 8.dp),
    ) {
        FilledTonalIconButton(
            onClick = onBackClick,
            modifier = Modifier.align(Alignment.CenterStart),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }

        Icon(
            imageVector = SystemUpdateIcon,
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .size(IconSize),
            tint = MaterialTheme.colorScheme.primary,
        )

        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
            FilledTonalIconButton(
                onClick = { menuExpanded = true },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.menu_more_options),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                if (showCheckAction) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.check_for_update)) },
                        enabled = canCheckForUpdates,
                        onClick = {
                            menuExpanded = false
                            onCheckClick()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.local_update_import)) },
                    onClick = {
                        menuExpanded = false
                        onLocalUpdateClick()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_preferences)) },
                    onClick = {
                        menuExpanded = false
                        onPreferencesClick()
                    },
                )
                val reportIssueUrl = stringResource(R.string.report_issue_url)
                if (reportIssueUrl.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.report_issues)) },
                        onClick = {
                            menuExpanded = false
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, reportIssueUrl.toUri())
                            )
                        },
                    )
                }
                updateOverflowActions.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(action.type.title(context)) },
                        enabled = action.enabled,
                        onClick = {
                            menuExpanded = false
                            onUpdateAction(action)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckForUpdateButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp, top = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth()
                .height(ButtonHeight),
            shape = RoundedCornerShape(ButtonHeight / 2),
        ) {
            Text(
                text = stringResource(R.string.check_for_update),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun DeviceInfoText(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(context, configuration.locales) { StringUtil.getCurrentLocale(context) }
    val securityPatch = remember(locale) {
        runCatching {
            StringUtil.formatSecurityPatchFullDate(context, DeviceInfoUtils.buildSecurityPatch)
        }.getOrDefault(DeviceInfoUtils.buildSecurityPatch)
    }

    Column(modifier = modifier) {
        InfoLine(stringResource(R.string.header_android_version_full, DeviceInfoUtils.androidVersion))
        InfoLine(stringResource(R.string.header_security_update_full, securityPatch))
    }
}

@Composable
private fun LastCheckedText(
    timestampMillis: Long,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dateText = remember(timestampMillis) {
        val date = DateUtils.formatDateTime(
            context,
            timestampMillis,
            DateUtils.FORMAT_SHOW_DATE or
                    DateUtils.FORMAT_ABBREV_MONTH or
                    DateUtils.FORMAT_NO_YEAR,
        )
        val time = DateFormat.getTimeFormat(context).format(Date(timestampMillis))
        "$date ($time)"
    }

    Column(modifier = modifier) {
        InfoLine(stringResource(R.string.header_last_check))
        InfoLine(dateText)
    }
}

@Composable
private fun InfoLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@UiModePreviews
@Composable
private fun SystemUpdateScreenUpToDatePreview() {
    SettingsTheme {
        SystemUpdateScreen(
            headline = "Your system is up to date",
            supportingText = null,
            isBusy = false,
            canCheckForUpdates = true,
            showDeviceInfo = false,
            lastCheckedTimestamp = 1_754_000_000_000L,
            onBackClick = {},
            onCheckClick = {},
            onLocalUpdateClick = {},
            onPreferencesClick = {},
        )
    }
}

@UiModePreviews
@Composable
private fun SystemUpdateScreenCheckingPreview() {
    SettingsTheme {
        SystemUpdateScreen(
            headline = "Checking for update…",
            supportingText = null,
            isBusy = true,
            canCheckForUpdates = false,
            showDeviceInfo = false,
            lastCheckedTimestamp = 0L,
            onBackClick = {},
            onCheckClick = {},
            onLocalUpdateClick = {},
            onPreferencesClick = {},
        )
    }
}
