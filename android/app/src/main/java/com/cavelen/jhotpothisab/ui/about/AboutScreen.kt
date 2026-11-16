package com.cavelen.jhotpothisab.ui.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cavelen.jhotpothisab.R
import com.cavelen.jhotpothisab.ui.theme.LocalUseDarkTheme
import kotlinx.coroutines.launch

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenUrl: ((String) -> Boolean)? = null
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")
    }

    val useDarkTheme = LocalUseDarkTheme.current
    val palette = remember(useDarkTheme) { aboutPalette(useDarkTheme) }
    val fontScale = LocalDensity.current.fontScale
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val unableToOpenLinkMsg = stringResource(R.string.err_unable_to_open_link)

    val handleOpenMoreApps: () -> Unit = {
        val opened = onOpenUrl?.invoke(CAVELEN_MORE_APPS_URL)
            ?: openExternalBrowserUrl(context, CAVELEN_MORE_APPS_URL)
        if (!opened) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(unableToOpenLinkMsg)
            }
        }
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(palette.background)
        ) {
            val compact = maxWidth < 360.dp || maxHeight < 620.dp
            val narrowWidth = maxWidth < 330.dp
            val useTwoByTwoFeatures = maxWidth < 350.dp || fontScale >= 1.3f

            Column(modifier = Modifier.fillMaxSize()) {
                AboutHeader(
                    title = stringResource(R.string.about_title),
                    subtitle = stringResource(R.string.about_subtitle),
                    palette = palette,
                    compact = compact,
                    onBack = onBack
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                                )
                            )
                            .padding(
                                horizontal = if (compact) 12.dp else 16.dp,
                                vertical = if (compact) 12.dp else 16.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 14.dp)
                    ) {
                        AppHeroCard(
                            appName = stringResource(R.string.app_name),
                            secondaryAppName = stringResource(R.string.about_hero_secondary_title),
                            tagline = stringResource(R.string.app_tagline),
                            description = stringResource(R.string.about_description),
                            palette = palette,
                            compact = compact,
                            narrowWidth = narrowWidth
                        )

                        AppInformationCard(
                            versionName = versionName,
                            palette = palette,
                            compact = compact
                        )

                        CoreFeaturesCard(
                            palette = palette,
                            compact = compact,
                            useTwoByTwoGrid = useTwoByTwoFeatures
                        )

                        ExploreMoreAppsCard(
                            palette = palette,
                            compact = compact,
                            onClick = handleOpenMoreApps
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        DeveloperBrandingFooter(palette = palette)
                    }
                }
            }
        }
    }
}

private fun openExternalBrowserUrl(context: Context, url: String): Boolean {
    if (!isSafeExternalHttpsUrl(url)) return false
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

private fun isSafeExternalHttpsUrl(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isEmpty() || trimmed.any { it.isISOControl() || it.isWhitespace() } || trimmed.contains('\\')) {
        return false
    }
    val uri = runCatching { URI.create(trimmed) }.getOrNull() ?: return false
    return uri.scheme?.lowercase(Locale.US) == "https" &&
        !uri.host.isNullOrBlank() &&
        uri.userInfo == null &&
        uri.port == -1
}
