/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package net.pixelos.ota.ui

import android.content.Intent
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlin.math.roundToInt

private val ContentMaxWidth = 560.dp
private val HorizontalPadding = 24.dp
private val IconSize = 48.dp
private val ButtonHeight = 56.dp
private val CardCornerRadius = 24.dp
private val CardPadding = 20.dp
private val CardSpacing = 16.dp
private val RowIconContainerSize = 40.dp
private val RowIconSize = 20.dp
private val HeroIconContainerSize = 56.dp
private val HeroIconSize = 28.dp
// Dates and captions under a title, a step quieter than the title itself.
private const val SecondaryTextAlpha = 0.8f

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
                }

                // Up to date: still show what the latest build changed.
                val latestChanges = (changelogState as? ChangelogState.Loaded)
                    ?.markdown
                    ?.takeIf { updateItem == null && it.isNotEmpty() }
                if (latestChanges != null) {
                    LatestChanges(
                        markdown = latestChanges,
                        modifier = Modifier.padding(
                            start = HorizontalPadding,
                            top = 32.dp,
                            end = HorizontalPadding,
                        ),
                    )
                }

                DeviceStatusCard(
                    showDeviceInfo = showDeviceInfo,
                    lastCheckedTimestamp = lastCheckedTimestamp,
                    modifier = Modifier.padding(
                        start = HorizontalPadding,
                        // The first card under the headline gets more room.
                        top = if (updateItem == null && latestChanges == null) {
                            32.dp
                        } else {
                            CardSpacing
                        },
                        end = HorizontalPadding,
                    ),
                )

                RomInfoCard(
                    info = romInfo,
                    modifier = Modifier.padding(
                        start = HorizontalPadding,
                        top = CardSpacing,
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
    val showsInstallInfo = item.progress == null &&
            item.actions.primary.type in setOf(
        UpdateActionType.START_DOWNLOAD,
        UpdateActionType.START_INSTALL,
    )
    // Anything but a plain full install means the update can't simply be
    // applied here, so that row is drawn as a warning.
    val installNoteIsWarning = item.installNote != R.string.list_full_install

    Column(modifier = modifier.fillMaxWidth()) {
        UpdateHeroCard(item)

        // The changelog sits behind a row so a long one doesn't push the
        // update details and actions off the screen.
        InfoCard(
            modifier = Modifier.padding(top = CardSpacing),
            title = stringResource(R.string.update_details_title),
        ) {
            val changelogSubtitle = when (changelogState) {
                ChangelogState.Idle -> null
                ChangelogState.Loading -> stringResource(R.string.changelog_loading)
                ChangelogState.Error -> stringResource(R.string.changelog_failed)
                is ChangelogState.Loaded -> if (changelogMarkdown == null) {
                    stringResource(R.string.changelog_empty)
                } else {
                    stringResource(R.string.changelog_view_summary)
                }
            }
            changelogSubtitle?.let {
                CardRow(
                    icon = Icons.Outlined.Description,
                    title = stringResource(R.string.changelog_sheet_title),
                    subtitle = it,
                    onClick = if (changelogMarkdown != null) {
                        { showChangelog = true }
                    } else {
                        null
                    },
                    trailingIcon = if (changelogMarkdown != null) {
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight
                    } else {
                        null
                    },
                )
            }
            if (showsInstallInfo && item.fileSize.isNotEmpty()) {
                CardRow(
                    icon = Icons.Outlined.Download,
                    title = stringResource(R.string.update_download_size),
                    subtitle = item.fileSize,
                )
            }
            if (item.androidUpdateInfo.isNotEmpty()) {
                CardRow(
                    icon = Icons.Outlined.Android,
                    title = stringResource(R.string.device_status_android_version),
                    subtitle = item.androidUpdateInfo,
                )
            }
            if (item.securityUpdate.isNotEmpty()) {
                CardRow(
                    icon = Icons.Outlined.Security,
                    title = stringResource(R.string.device_status_security_update),
                    subtitle = item.securityUpdate,
                )
            }
            CardRow(
                icon = if (installNoteIsWarning) {
                    Icons.Outlined.ErrorOutline
                } else {
                    Icons.Outlined.CheckCircle
                },
                title = stringResource(R.string.update_install_type),
                subtitle = stringResource(item.installNote, stringResource(R.string.brand_name)),
                warning = installNoteIsWarning,
            )
        }

        if (showsInstallInfo) {
            Row(
                modifier = Modifier.padding(start = 8.dp, top = 12.dp, end = 8.dp),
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

    if (showChangelog && changelogMarkdown != null) {
        ChangelogBottomSheet(
            subtitle = "${item.buildVersion} • ${item.buildDate}",
            markdown = changelogMarkdown,
            onDismiss = { showChangelog = false },
        )
    }
}

/**
 * The offered build at a glance, in the theme's accent colour so it stands
 * apart from the plain cards under it, with the download progress inside.
 */
@Composable
private fun UpdateHeroCard(item: UpdateItemState) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = contentColor,
    ) {
        Column(modifier = Modifier.padding(CardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(HeroIconContainerSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(HeroIconSize),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                ) {
                    Text(
                        text = item.buildVersion,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = DisplaySmallEmphasizedFontFamily,
                        color = contentColor,
                    )
                    Text(
                        text = item.buildDate,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = SecondaryTextAlpha),
                    )
                }
            }

            if (item.status.isNotEmpty() && item.progress == null) {
                Text(
                    text = item.status,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }

            item.progress?.let { UpdateProgress(it, item.status) }
        }
    }
}

@Composable
private fun LatestChanges(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    var showChangelog by remember { mutableStateOf(false) }

    InfoCard(modifier = modifier) {
        CardRow(
            icon = Icons.Outlined.NewReleases,
            title = stringResource(R.string.changelog_latest_title),
            subtitle = stringResource(R.string.changelog_latest_summary),
            onClick = { showChangelog = true },
            trailingIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        )
    }

    if (showChangelog) {
        ChangelogBottomSheet(
            subtitle = DeviceInfoUtils.buildVersion,
            markdown = markdown,
            onDismiss = { showChangelog = false },
        )
    }
}

/** The full changelog, opened from a changelog row and scrolled on its own. */
@Composable
private fun ChangelogBottomSheet(
    subtitle: String,
    markdown: String,
    onDismiss: () -> Unit,
) {
    // Open straight to full height: a changelog is read, not peeked at.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.changelog_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = DisplaySmallEmphasizedFontFamily,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = HorizontalPadding),
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(
                        start = HorizontalPadding,
                        top = 4.dp,
                        end = HorizontalPadding,
                    ),
                )
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(top = 16.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = HorizontalPadding,
                        top = 16.dp,
                        end = HorizontalPadding,
                        bottom = 32.dp,
                    ),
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
    val hasContent = info.maintainer.isNotBlank() || info.notice.isNotBlank() ||
            info.donateUrl.isNotBlank() || info.links.isNotEmpty()
    // The installed build and kernel moved to DeviceStatusCard, so a feed
    // without an info file leaves nothing to show here.
    if (!hasContent) return

    InfoCard(
        modifier = modifier,
        title = stringResource(R.string.rom_info_title),
    ) {
        if (info.maintainer.isNotBlank()) {
            val hasUrl = info.maintainerUrl.isNotBlank()
            CardRow(
                icon = Icons.Outlined.Person,
                title = stringResource(R.string.rom_info_maintainer),
                subtitle = info.maintainer,
                onClick = if (hasUrl) {
                    { openUrl(info.maintainerUrl) }
                } else {
                    null
                },
                trailingIcon = if (hasUrl) Icons.AutoMirrored.Outlined.OpenInNew else null,
            )
        }

        info.links.forEach { link ->
            CardRow(
                icon = Icons.Outlined.Link,
                title = link.title,
                onClick = { openUrl(link.url) },
                trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew,
            )
        }

        if (info.notice.isNotBlank()) {
            MarkdownText(
                markdown = info.notice,
                modifier = Modifier.padding(horizontal = CardPadding, vertical = 8.dp),
            )
        }

        if (info.donateUrl.isNotBlank()) {
            FilledTonalButton(
                onClick = { openUrl(info.donateUrl) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = CardPadding, top = 8.dp, end = CardPadding, bottom = 12.dp),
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
    }
}

/**
 * What is running now: the Android version and security patch, the build and
 * kernel, and when the feed was last read.
 */
@Composable
private fun DeviceStatusCard(
    showDeviceInfo: Boolean,
    lastCheckedTimestamp: Long,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(context, configuration.locales) { StringUtil.getCurrentLocale(context) }
    val securityPatch = remember(locale) {
        runCatching {
            StringUtil.formatSecurityPatchFullDate(context, DeviceInfoUtils.buildSecurityPatch)
        }.getOrDefault(DeviceInfoUtils.buildSecurityPatch)
    }
    // ro.custom.version is the full build name, date included.
    val installedBuild = DeviceInfoUtils.buildVersion
    val kernel = remember { System.getProperty("os.version").orEmpty() }
    val lastChecked = remember(lastCheckedTimestamp) {
        if (lastCheckedTimestamp <= 0) {
            ""
        } else {
            val date = DateUtils.formatDateTime(
                context,
                lastCheckedTimestamp,
                DateUtils.FORMAT_SHOW_DATE or
                        DateUtils.FORMAT_ABBREV_MONTH or
                        DateUtils.FORMAT_NO_YEAR,
            )
            val time = DateFormat.getTimeFormat(context).format(Date(lastCheckedTimestamp))
            "$date, $time"
        }
    }

    InfoCard(
        modifier = modifier,
        title = stringResource(R.string.device_status_title),
    ) {
        if (showDeviceInfo) {
            CardRow(
                icon = Icons.Outlined.Android,
                title = stringResource(R.string.device_status_android_version),
                subtitle = DeviceInfoUtils.androidVersion,
            )
            CardRow(
                icon = Icons.Outlined.Security,
                title = stringResource(R.string.device_status_security_update),
                subtitle = securityPatch,
            )
        }
        if (installedBuild.isNotEmpty()) {
            CardRow(
                icon = Icons.Outlined.PhoneAndroid,
                title = stringResource(R.string.device_status_build),
                subtitle = installedBuild,
            )
        }
        if (kernel.isNotEmpty()) {
            CardRow(
                icon = Icons.Outlined.Memory,
                title = stringResource(R.string.device_status_kernel),
                subtitle = kernel,
            )
        }
        if (lastChecked.isNotEmpty()) {
            CardRow(
                icon = Icons.Outlined.Schedule,
                title = stringResource(R.string.device_status_last_checked),
                subtitle = lastChecked,
            )
        }
    }
}

/** A rounded card holding [CardRow]s, with an optional small section title. */
@Composable
private fun InfoCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            title?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(
                        start = CardPadding,
                        top = 12.dp,
                        end = CardPadding,
                        bottom = 4.dp,
                    ),
                )
            }
            content()
        }
    }
}

/**
 * One line of a card: an icon in a tonal circle, a title with an optional
 * value under it and, when it does something, a trailing hint. The whole row
 * is the touch target, edge to edge of the card.
 */
@Composable
private fun CardRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailingIcon: ImageVector? = null,
    warning: Boolean = false,
) {
    val iconContainerColor = if (warning) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val iconColor = if (warning) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = CardPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(RowIconContainerSize)
                .clip(CircleShape)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(RowIconSize),
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailingIcon?.let {
            Icon(
                imageVector = it,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(RowIconSize),
            )
        }
    }
}

@Composable
private fun UpdateProgress(progress: ProgressState, status: String) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp),
    ) {
        when (progress) {
            is ProgressState.Determinate -> {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = stringResource(
                            R.string.update_progress_percent,
                            progress.percent.roundToInt(),
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = DisplaySmallEmphasizedFontFamily,
                        color = contentColor,
                    )
                    if (status.isNotEmpty()) {
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor.copy(alpha = SecondaryTextAlpha),
                            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                        )
                    }
                }
                LinearWavyProgressIndicator(
                    progress = { progress.percent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                val caption = listOf(progress.downloadedSize, progress.eta)
                    .filter { it.isNotEmpty() }
                    .joinToString(" • ")
                if (caption.isNotEmpty()) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = SecondaryTextAlpha),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            ProgressState.Indeterminate -> {
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = status.ifEmpty {
                        stringResource(R.string.downloading_installing_caption)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = SecondaryTextAlpha),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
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
