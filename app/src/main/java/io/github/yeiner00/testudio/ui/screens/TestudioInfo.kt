package io.github.yeiner00.testudio.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.yeiner00.testudio.BuildConfig
import io.github.yeiner00.testudio.R
import io.github.yeiner00.testudio.ui.theme.*

internal enum class InfoPage { Library, Welcome, About, Guide, Privacy, FirstPrivacy }

@Composable
internal fun TestudioInfo(page: InfoPage, onNavigate: (InfoPage) -> Unit, onStart: () -> Unit) {
    val first = page == InfoPage.Welcome
    val back = when (page) {
        InfoPage.FirstPrivacy -> InfoPage.Welcome
        InfoPage.Privacy, InfoPage.Guide -> InfoPage.About
        else -> InfoPage.Library
    }
    BackHandler(enabled = !first) { onNavigate(back) }
    Surface(Modifier.fillMaxSize(), color = BackgroundPaper) {
        Column(Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (!first) {
                Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onNavigate(back) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
                    }
                    Text(stringResource(when (page) {
                        InfoPage.About -> R.string.about_title
                        InfoPage.Guide -> R.string.welcome_replay
                        else -> R.string.privacy_title
                    }), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                }
            }
            key(page) {
                Column(
                    Modifier.widthIn(max = 560.dp).fillMaxSize()
                        .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
                ) {
                    when (page) {
                        InfoPage.FirstPrivacy, InfoPage.Privacy -> Policy()
                        InfoPage.About -> About(onNavigate)
                        else -> {
                            Brand()
                            Text(stringResource(R.string.welcome_title), textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.semantics { heading() })
                            Text(stringResource(R.string.welcome_body), textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyLarge, color = InkSecondary)
                            Surface(shape = MaterialTheme.shapes.extraLarge, color = SurfaceWhite) {
                                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                    Hint(Icons.Outlined.Style, R.string.welcome_deck, R.string.welcome_deck_body)
                                    Hint(Icons.Outlined.Flag, R.string.welcome_review, R.string.welcome_review_body)
                                    Hint(Icons.Outlined.Add, R.string.welcome_import, R.string.welcome_import_body)
                                }
                            }
                            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                                shape = MaterialTheme.shapes.large,
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltAccent, contentColor = BackgroundPaper)) {
                                Text(stringResource(R.string.welcome_start), style = MaterialTheme.typography.titleMedium)
                            }
                            if (first) TextButton(onClick = { onNavigate(InfoPage.FirstPrivacy) }) {
                                Text(stringResource(R.string.privacy_title), color = CobaltAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Image(painterResource(R.drawable.testudio_book), null, Modifier.height(56.dp))
        Image(painterResource(R.drawable.testudio_name), stringResource(R.string.library_title), Modifier.height(34.dp))
    }
}

@Composable
private fun Hint(icon: ImageVector, title: Int, body: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(shape = CircleShape, color = CobaltSoft) {
            Icon(icon, null, Modifier.padding(10.dp).size(22.dp), tint = CobaltAccent)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        }
    }
}

@Composable
private fun About(onNavigate: (InfoPage) -> Unit) {
    Brand()
    Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
        color = CobaltAccent, style = MaterialTheme.typography.labelLarge)
    Text(stringResource(R.string.about_summary), textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge, color = InkSecondary)
    Surface(shape = MaterialTheme.shapes.large, color = SurfaceWhite) {
        Column {
            InfoLink(Icons.AutoMirrored.Outlined.HelpOutline, R.string.welcome_replay) { onNavigate(InfoPage.Guide) }
            HorizontalDivider(color = HairlineBorder)
            InfoLink(Icons.Outlined.PrivacyTip, R.string.privacy_title) { onNavigate(InfoPage.Privacy) }
        }
    }
    val context = LocalContext.current
    val email = stringResource(R.string.support_email)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.about_support), style = MaterialTheme.typography.labelLarge, color = InkSecondary)
        Text(stringResource(R.string.developer_name), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleMedium)
        SelectionContainer {
            Text(email, Modifier.clickable {
                try {
                    context.startActivity(Intent(Intent.ACTION_SENDTO, "mailto:$email?subject=Testudio".toUri()))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.about_no_email, Toast.LENGTH_LONG).show()
                }
            }.padding(14.dp), color = CobaltAccent)
        }
    }
}

@Composable
private fun InfoLink(icon: ImageVector, label: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = CobaltAccent)
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = InkSecondary)
    }
}

@Composable
private fun Policy() {
    SelectionContainer {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.policy_date), color = CobaltAccent, style = MaterialTheme.typography.labelLarge)
            stringArrayResource(R.array.policy_sections).toList().chunked(2).forEach { (title, body) ->
                Text(title, modifier = Modifier.padding(top = 10.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyLarge, color = InkSecondary)
            }
        }
    }
}
