package pk.nivala.app.update

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import pk.nivala.app.R
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.core.domain.update.AppRelease
import pk.nivala.core.domain.update.UpdateError
import pk.nivala.core.domain.update.UpdateState
import java.util.Locale

@Composable
fun UpdateRoot(viewModel: UpdateViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Checks on every return to the app; the updater itself limits real requests to one every 6 hours.
    LifecycleStartEffect(viewModel) {
        viewModel.onAction(UpdateAction.OnAppStart)
        onStopOrDispose { }
    }
    if (state.visible) UpdateSheet(state, viewModel::onAction)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSheet(state: UpdateUiState, onAction: (UpdateAction) -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { onAction(UpdateAction.OnLater) },
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Space.gutter)
                .padding(bottom = Space.lg)
                .animateContentSize(spring(stiffness = 500f)),
        ) {
            AnimatedContent(
                targetState = state.update.stage(),
                transitionSpec = {
                    (fadeIn(tween(220, delayMillis = 60)) + scaleIn(tween(260), initialScale = 0.92f))
                        .togetherWith(fadeOut(tween(120)))
                },
                label = "update-stage",
            ) { stage ->
                when (stage) {
                    Stage.CHECKING -> Checking()
                    Stage.UP_TO_DATE -> Message(Icons.Rounded.Verified, stringResource(R.string.update_up_to_date), stringResource(R.string.update_up_to_date_body, state.current)) {
                        Button(onClick = { onAction(UpdateAction.OnLater) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(stringResource(R.string.update_ok))
                        }
                    }
                    Stage.FAILED -> {
                        val failed = state.update as? UpdateState.Failed
                        Message(Icons.Rounded.CloudOff, stringResource(R.string.update_failed), stringResource(failed?.error.message())) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                                OutlinedButton(onClick = { onAction(UpdateAction.OnLater) }, Modifier.weight(1f).heightIn(min = 52.dp)) {
                                    Text(stringResource(R.string.update_later))
                                }
                                Button(
                                    onClick = { onAction(if (failed?.release != null) UpdateAction.OnDownload else UpdateAction.OnRetry) },
                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                ) { Text(stringResource(R.string.update_retry)) }
                            }
                        }
                    }
                    Stage.RELEASE -> Release(state, onAction)
                }
            }
        }
    }
}

private enum class Stage { CHECKING, UP_TO_DATE, FAILED, RELEASE }

private fun UpdateState.stage(): Stage = when (this) {
    UpdateState.Idle, UpdateState.Checking -> Stage.CHECKING
    UpdateState.UpToDate -> Stage.UP_TO_DATE
    is UpdateState.Failed -> Stage.FAILED
    is UpdateState.Available, is UpdateState.Downloading, is UpdateState.Ready -> Stage.RELEASE
}

private fun UpdateError?.message(): Int = when (this) {
    UpdateError.NO_INTERNET -> R.string.update_error_internet
    UpdateError.NO_FEED -> R.string.update_error_feed
    UpdateError.BAD_FILE -> R.string.update_error_file
    UpdateError.DISK_FULL -> R.string.update_error_disk
    UpdateError.UNKNOWN, null -> R.string.update_error_unknown
}

@Composable
private fun Checking() {
    Column(Modifier.fillMaxWidth().padding(vertical = Space.xl), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(Space.md))
        Text(stringResource(R.string.update_checking), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Message(icon: ImageVector, title: String, body: String, actions: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(Space.sm))
        Badge(icon)
        Spacer(Modifier.height(Space.md))
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(Space.xs))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(Space.lg))
        actions()
    }
}

@Composable
private fun Badge(icon: ImageVector, pulsing: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ring by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "ring",
    )
    Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
        if (pulsing) {
            Canvas(Modifier.size(84.dp)) {
                drawCircle(scheme.primary.copy(alpha = 0.35f * (1f - ring)), radius = size.minDimension / 2 * (0.7f + 0.3f * ring))
            }
        }
        Box(
            Modifier.size(60.dp).background(scheme.primary.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(32.dp))
        }
    }
}

@Composable
private fun Release(state: UpdateUiState, onAction: (UpdateAction) -> Unit) {
    val update = state.update
    val release = when (update) {
        is UpdateState.Available -> update.release
        is UpdateState.Downloading -> update.release
        is UpdateState.Ready -> update.release
        else -> return
    }
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(
                when (update) {
                    is UpdateState.Ready -> Icons.Rounded.CheckCircle
                    is UpdateState.Downloading -> Icons.Rounded.Download
                    else -> Icons.Rounded.NewReleases
                },
                pulsing = update is UpdateState.Downloading,
            )
            Spacer(Modifier.width(Space.sm))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(if (update is UpdateState.Ready) R.string.update_ready else R.string.update_available),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    buildAnnotatedString {
                        append(state.current)
                        append("  →  ")
                        withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.Bold)) { append(release.version.toString()) }
                        if (release.sizeBytes > 0) append("  ·  ${megabytes(release.sizeBytes)}")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(Space.md))
        Text(stringResource(R.string.update_whats_new), style = MaterialTheme.typography.titleSmall, color = scheme.primary)
        Spacer(Modifier.height(Space.xs))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(scheme.surfaceContainerHigh)
                .verticalScroll(rememberScrollState())
                .padding(Space.md),
        ) {
            Changelog(release)
        }
        Spacer(Modifier.height(Space.lg))
        when (update) {
            is UpdateState.Downloading -> DownloadProgress(update, onAction)
            is UpdateState.Ready -> {
                if (state.needsPermission) {
                    Text(
                        stringResource(R.string.update_permission),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Space.sm))
                }
                Button(onClick = { onAction(UpdateAction.OnInstall) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Icon(Icons.Rounded.InstallMobile, contentDescription = null)
                    Spacer(Modifier.width(Space.xs))
                    Text(stringResource(R.string.update_install))
                }
            }
            else -> Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                OutlinedButton(onClick = { onAction(UpdateAction.OnLater) }, Modifier.weight(1f).heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.update_later))
                }
                Button(onClick = { onAction(UpdateAction.OnDownload) }, Modifier.weight(1.4f).heightIn(min = 56.dp)) {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(Modifier.width(Space.xs))
                    Text(stringResource(R.string.update_download))
                }
            }
        }
    }
}

/** A thick bar that eases toward the real progress, with a light sweeping across it while bytes arrive. */
@Composable
private fun DownloadProgress(update: UpdateState.Downloading, onAction: (UpdateAction) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val target = update.progress ?: 0f
    val shown by animateFloatAsState(target, tween(300, easing = FastOutSlowInEasing), label = "progress")
    val sweep = rememberInfiniteTransition(label = "sweep")
    val x by sweep.animateFloat(-0.3f, 1.3f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "x")
    val label = update.progress?.let { "${(it * 100).toInt()}%" } ?: megabytes(update.downloadedBytes)
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(stringResource(R.string.update_downloading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(label, style = MaterialTheme.typography.titleMedium, color = scheme.primary)
        }
        Spacer(Modifier.height(Space.sm))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(14.dp)
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f) },
        ) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(scheme.surfaceContainerHighest, cornerRadius = r)
            val w = if (update.progress == null) size.width * 0.3f else size.width * shown
            val left = if (update.progress == null) size.width * x.coerceIn(0f, 0.7f) else 0f
            drawRoundRect(scheme.primary, topLeft = Offset(left, 0f), size = Size(w, size.height), cornerRadius = r)
            if (update.progress != null && w > 0f) {
                val cx = w * x
                drawRoundRect(
                    Brush.horizontalGradient(
                        listOf(scheme.primary.copy(alpha = 0f), androidx.compose.ui.graphics.Color.White.copy(alpha = 0.35f), scheme.primary.copy(alpha = 0f)),
                        startX = cx - 80f,
                        endX = cx + 80f,
                    ),
                    size = Size(w, size.height),
                    cornerRadius = r,
                )
            }
        }
        Spacer(Modifier.height(Space.xs))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                megabytes(update.downloadedBytes) + (update.release.sizeBytes.takeIf { it > 0 }?.let { " / ${megabytes(it)}" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).graphicsLayer { },
            )
            TextButton(onClick = { onAction(UpdateAction.OnCancel) }, colors = ButtonDefaults.textButtonColors(contentColor = scheme.onSurfaceVariant)) {
                Text(stringResource(R.string.update_cancel))
            }
        }
    }
}

/** Renders the release notes: "## heading", "- item" or "* item", and **bold**. */
@Composable
private fun Changelog(release: AppRelease) {
    val scheme = MaterialTheme.colorScheme
    val lines = release.notes.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
    if (lines.isEmpty()) {
        Text(stringResource(R.string.update_no_notes), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEach { raw ->
            val line = raw.trimStart()
            when {
                line.startsWith("#") -> Text(
                    line.trimStart('#').trim().stripMarks(),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
                line.startsWith("- ") || line.startsWith("* ") -> Row {
                    Box(Modifier.padding(top = 8.dp, end = 10.dp).size(6.dp).background(scheme.primary, CircleShape))
                    Text(line.drop(2).bold(), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                }
                else -> Text(line.bold(), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
        }
    }
}

private fun String.stripMarks() = replace("**", "").replace("`", "")

private fun String.bold() = buildAnnotatedString {
    val parts = this@bold.replace("`", "").split("**")
    parts.forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) } else append(part)
    }
}

private fun megabytes(bytes: Long): String = String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
