package pk.nivala.feature.goal.presentation.plan

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.core.net.toUri
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pk.nivala.core.designsystem.components.NivalaCard
import pk.nivala.core.designsystem.components.SettingsRow
import pk.nivala.core.designsystem.theme.MacroColors
import pk.nivala.core.designsystem.theme.MealColors
import pk.nivala.core.designsystem.theme.NivalaTheme
import pk.nivala.core.designsystem.theme.Space
import pk.nivala.feature.goal.presentation.R

private const val REPO = "https://github.com/itsxrp/nivala"

/** Where bug reports and feature requests go. They are sent from the user's own email app. */
private const val FEEDBACK_EMAIL = "mnauman8@outlook.com"

@Composable
fun SettingsScreen(
    state: PlanState,
    onAction: (PlanAction) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.lg),
        ) {
            item(key = "bar") {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(start = Space.xs, end = Space.gutter, top = Space.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.settings_back))
                    }
                    Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() })
                }
            }
            item(key = "settings") { SettingsCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "data") { DataCard(state, onAction, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "feedback") { FeedbackCard(state, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "about") { AboutCard(state, Modifier.padding(horizontal = Space.gutter)) }
            item(key = "credits") { CreditsCard(Modifier.padding(horizontal = Space.gutter)) }
            item(key = "note") {
                Text(
                    stringResource(R.string.goal_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Space.gutter).navigationBarsPadding(),
                )
            }
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(Space.lg))
    }
}

@Composable
private fun AboutCard(state: PlanState, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val uri = LocalUriHandler.current
    Column(modifier) {
        GroupTitle(stringResource(R.string.about_title))
        NivalaCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Space.xs)) {
            Row(Modifier.padding(horizontal = Space.lg, vertical = Space.md), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).background(scheme.primary, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("ن", style = MaterialTheme.typography.headlineMedium, color = scheme.onPrimary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(Space.md))
                Column {
                    Text(stringResource(R.string.about_name), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.plan_update_version, state.appVersion), style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant)
                }
            }
            Text(
                stringResource(R.string.about_body),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Space.lg, end = Space.lg, bottom = Space.md),
            )
            HorizontalDivider(Modifier.padding(start = 68.dp), color = scheme.outlineVariant)
            SettingsRow(
                icon = Icons.Rounded.Lock,
                color = MacroColors.Fiber,
                title = stringResource(R.string.about_privacy_title),
                subtitle = stringResource(R.string.about_privacy_body),
            )
            HorizontalDivider(Modifier.padding(start = 68.dp), color = scheme.outlineVariant)
            SettingsRow(
                icon = Icons.Rounded.NewReleases,
                color = MealColors.Breakfast,
                title = stringResource(R.string.about_changelog),
                subtitle = stringResource(R.string.about_changelog_body),
                onClick = { uri.openUri("$REPO/releases") },
            )
            HorizontalDivider(Modifier.padding(start = 68.dp), color = scheme.outlineVariant)
            SettingsRow(
                icon = Icons.Rounded.Code,
                color = MealColors.Dinner,
                title = stringResource(R.string.about_source),
                subtitle = stringResource(R.string.about_source_body),
                onClick = { uri.openUri(REPO) },
            )
        }
    }
}

/**
 * Opens the user's email app with the address, a subject and a short template filled in. Nothing is
 * sent until they press send; the app version and Android version are included to help with bugs.
 */
@Composable
private fun FeedbackCard(state: PlanState, modifier: Modifier) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val device = stringResource(R.string.feedback_device, state.appVersion, Build.VERSION.RELEASE, Build.MODEL)
    val noApp = stringResource(R.string.feedback_no_app, FEEDBACK_EMAIL)
    fun compose(subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, body + "\n\n" + device)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, noApp, Toast.LENGTH_LONG).show()
        }
    }
    val bugSubject = stringResource(R.string.feedback_bug_subject, state.appVersion)
    val bugBody = stringResource(R.string.feedback_bug_template)
    val ideaSubject = stringResource(R.string.feedback_idea_subject)
    val ideaBody = stringResource(R.string.feedback_idea_template)
    Column(modifier) {
        GroupTitle(stringResource(R.string.feedback_title))
        NivalaCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Space.xs)) {
            SettingsRow(
                icon = Icons.Rounded.BugReport,
                color = MacroColors.Protein,
                title = stringResource(R.string.feedback_bug),
                subtitle = stringResource(R.string.feedback_bug_body),
                onClick = { compose(bugSubject, bugBody) },
            )
            HorizontalDivider(Modifier.padding(start = 68.dp), color = scheme.outlineVariant)
            SettingsRow(
                icon = Icons.Rounded.Lightbulb,
                color = MealColors.Breakfast,
                title = stringResource(R.string.feedback_idea),
                subtitle = stringResource(R.string.feedback_idea_body),
                onClick = { compose(ideaSubject, ideaBody) },
            )
            HorizontalDivider(Modifier.padding(start = 68.dp), color = scheme.outlineVariant)
            SettingsRow(
                icon = Icons.Rounded.Email,
                color = MealColors.Dinner,
                title = stringResource(R.string.feedback_other),
                subtitle = FEEDBACK_EMAIL,
                onClick = { compose(context.getString(R.string.feedback_other_subject), "") },
            )
        }
    }
}

private data class Credit(val name: Int, val use: Int, val url: String)

private val credits = listOf(
    Credit(R.string.credit_usda, R.string.credit_usda_use, "https://fdc.nal.usda.gov"),
    Credit(R.string.credit_off, R.string.credit_off_use, "https://world.openfoodfacts.org"),
    Credit(R.string.credit_matvare, R.string.credit_matvare_use, "https://www.matvaretabellen.no/en/psyllium-husk/"),
    Credit(R.string.credit_fsa, R.string.credit_fsa_use, "https://www.food.gov.uk"),
    Credit(R.string.credit_who, R.string.credit_who_use, "https://www.who.int/news-room/fact-sheets/detail/healthy-diet"),
    Credit(R.string.credit_formulas, R.string.credit_formulas_use, "https://pubmed.ncbi.nlm.nih.gov/2305711/"),
    Credit(R.string.credit_mlkit, R.string.credit_mlkit_use, "https://developers.google.com/ml-kit"),
    Credit(R.string.credit_fudai, R.string.credit_fudai_use, "https://github.com/apoorvdarshan/fud-ai"),
    Credit(R.string.credit_apps, R.string.credit_apps_use, "https://github.com/simonoppowa/OpenNutriTracker"),
    Credit(R.string.credit_fonts, R.string.credit_fonts_use, "https://fonts.google.com"),
    Credit(R.string.credit_android, R.string.credit_android_use, "https://developer.android.com/jetpack"),
)

/** Every outside source in one place, instead of naming them across the app. */
@Composable
private fun CreditsCard(modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val uri = LocalUriHandler.current
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        GroupTitle(stringResource(R.string.credits_title))
        NivalaCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Space.xs)) {
            SettingsRow(
                icon = Icons.Rounded.Favorite,
                color = scheme.primary,
                title = stringResource(R.string.credits_row),
                subtitle = stringResource(if (open) R.string.credits_hide else R.string.credits_show),
                onClick = { open = !open },
            )
            AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column(Modifier.padding(start = Space.lg, end = Space.lg, bottom = Space.md), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    credits.forEach { c ->
                        Row(Modifier.fillMaxWidth()) {
                            Box(Modifier.padding(top = 7.dp).size(6.dp).background(scheme.primary, CircleShape))
                            Spacer(Modifier.width(Space.sm))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(c.name), style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(bottom = 2.dp))
                                Text(stringResource(c.use), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                Text(
                                    c.url.removePrefix("https://"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.primary,
                                    modifier = Modifier
                                        .clickable(onClickLabel = stringResource(c.name)) { uri.openUri(c.url) }
                                        .padding(vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1800)
@Composable
private fun SettingsPreview() {
    NivalaTheme {
        SettingsScreen(state = PlanState(isLoading = false, appVersion = "1.1.0"), onAction = {}, onBack = {})
    }
}
