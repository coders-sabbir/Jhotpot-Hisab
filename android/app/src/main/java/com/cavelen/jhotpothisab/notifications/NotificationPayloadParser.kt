package com.cavelen.jhotpothisab.notifications

import com.cavelen.jhotpothisab.domain.model.AppLanguage
import java.net.URI
import java.util.Locale

object NotificationPayloadParser {

    fun parseMessage(
        notificationTitle: String?,
        notificationBody: String?,
        data: Map<String, String>,
        language: AppLanguage,
        defaultTitle: String,
        defaultBody: String
    ): ParsedNotificationPayload {
        val resolvedTitle = when (language) {
            AppLanguage.BANGLA -> firstNonBlank(
                data[UpdateNotificationConstants.KEY_TITLE_BN],
                notificationTitle,
                data["title"],
                data[UpdateNotificationConstants.KEY_TITLE_EN],
                defaultTitle
            )
            AppLanguage.ENGLISH -> firstNonBlank(
                data[UpdateNotificationConstants.KEY_TITLE_EN],
                notificationTitle,
                data["title"],
                data[UpdateNotificationConstants.KEY_TITLE_BN],
                defaultTitle
            )
        }

        val resolvedBody = when (language) {
            AppLanguage.BANGLA -> firstNonBlank(
                data[UpdateNotificationConstants.KEY_BODY_BN],
                notificationBody,
                data["body"],
                data[UpdateNotificationConstants.KEY_BODY_EN],
                defaultBody
            )
            AppLanguage.ENGLISH -> firstNonBlank(
                data[UpdateNotificationConstants.KEY_BODY_EN],
                notificationBody,
                data["body"],
                data[UpdateNotificationConstants.KEY_BODY_BN],
                defaultBody
            )
        }

        return ParsedNotificationPayload(
            title = resolvedTitle,
            body = resolvedBody,
            tapAction = resolveTapAction(data)
        )
    }

    fun resolveTapAction(data: Map<String, String>): NotificationTapAction {
        val openTarget = data[UpdateNotificationConstants.KEY_OPEN_TARGET]
            ?.trim()
            ?.lowercase(Locale.US)

        if (openTarget == UpdateNotificationConstants.TARGET_APP) {
            return NotificationTapAction.OpenApp
        }

        val candidateUrl = listOf(
            data[UpdateNotificationConstants.KEY_PLAY_STORE_URL],
            data[UpdateNotificationConstants.KEY_UPDATE_URL],
            data[UpdateNotificationConstants.KEY_URL]
        ).firstOrNull { !it.isNullOrBlank() }

        val safePlayStoreUrl = validatePlayStoreUrl(candidateUrl)
        return if (safePlayStoreUrl != null) {
            NotificationTapAction.OpenPlayStore(safePlayStoreUrl)
        } else {
            NotificationTapAction.OpenApp
        }
    }

    /**
     * Allows ONLY official Google Play Store URLs (`https://play.google.com/store/apps/...`
     * or `market://details?id=...`). Rejects arbitrary web URLs, APK downloads, scripts, and
     * malformed intents.
     */
    fun validatePlayStoreUrl(rawUrl: String?): String? {
        val candidate = rawUrl.orEmpty()
        if (candidate.isEmpty() || candidate.length > 512) return null
        if (candidate.any { it.isISOControl() || it.isWhitespace() } || candidate.contains('\\')) {
            return null
        }

        val lower = candidate.lowercase(Locale.US)
        if (lower.endsWith(".apk") || lower.endsWith(".aab") || lower.endsWith(".zip") || lower.contains(".apk")) {
            return null
        }

        val uri = runCatching { URI.create(candidate) }.getOrNull() ?: return null
        if (uri.userInfo != null || uri.port != -1 || uri.rawFragment != null) {
            return null
        }

        val scheme = uri.scheme?.lowercase(Locale.US) ?: return null
        val host = uri.host?.lowercase(Locale.US) ?: return null
        val path = uri.path.orEmpty()
        val query = uri.rawQuery.orEmpty()
        val hasValidPackageId = PLAY_STORE_ID_QUERY_REGEX.containsMatchIn(query)

        return when {
            scheme == "https" &&
                host == "play.google.com" &&
                path == "/store/apps/details" &&
                hasValidPackageId -> candidate

            scheme == "market" &&
                host == "details" &&
                hasValidPackageId -> candidate

            else -> null
        }
    }

    private val PLAY_STORE_ID_QUERY_REGEX =
        Regex("""(?:^|&)id=[a-zA-Z][a-zA-Z0-9_]*(?:\.[a-zA-Z0-9_]+)+(?:&|$)""")

    private fun firstNonBlank(vararg values: String?): String {
        for (value in values) {
            val trimmed = value?.trim()
            if (!trimmed.isNullOrEmpty()) return trimmed
        }
        return ""
    }
}
