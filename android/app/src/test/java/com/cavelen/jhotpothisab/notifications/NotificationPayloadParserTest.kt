package com.cavelen.jhotpothisab.notifications

import com.cavelen.jhotpothisab.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPayloadParserTest {

    @Test
    fun `parseMessage prefers Bangla localized keys when language is BANGLA`() {
        val parsed = NotificationPayloadParser.parseMessage(
            notificationTitle = "Console Title",
            notificationBody = "Console Body",
            data = mapOf(
                "title_bn" to "নতুন ভার্সন ১.১.০",
                "body_bn" to "নতুন হিসাব ও রিপোর্ট সুবিধা যুক্ত হয়েছে।",
                "title_en" to "Version 1.1.0 Released",
                "body_en" to "New billing and report features added."
            ),
            language = AppLanguage.BANGLA,
            defaultTitle = "Default Title",
            defaultBody = "Default Body"
        )

        assertEquals("নতুন ভার্সন ১.১.০", parsed.title)
        assertEquals("নতুন হিসাব ও রিপোর্ট সুবিধা যুক্ত হয়েছে।", parsed.body)
    }

    @Test
    fun `parseMessage prefers English localized keys when language is ENGLISH`() {
        val parsed = NotificationPayloadParser.parseMessage(
            notificationTitle = "Console Title",
            notificationBody = "Console Body",
            data = mapOf(
                "title_bn" to "নতুন ভার্সন ১.১.০",
                "body_bn" to "নতুন সুবিধা যুক্ত হয়েছে।",
                "title_en" to "Version 1.1.0 Released",
                "body_en" to "New billing and report features added."
            ),
            language = AppLanguage.ENGLISH,
            defaultTitle = "Default Title",
            defaultBody = "Default Body"
        )

        assertEquals("Version 1.1.0 Released", parsed.title)
        assertEquals("New billing and report features added.", parsed.body)
    }

    @Test
    fun `parseMessage uses standard Firebase Console notification fields when custom data absent`() {
        val parsed = NotificationPayloadParser.parseMessage(
            notificationTitle = "Jhotpot Hisab v1.1",
            notificationBody = "Faster sales reports are now live!",
            data = emptyMap(),
            language = AppLanguage.BANGLA,
            defaultTitle = "Default Title",
            defaultBody = "Default Body"
        )

        assertEquals("Jhotpot Hisab v1.1", parsed.title)
        assertEquals("Faster sales reports are now live!", parsed.body)
        assertTrue(parsed.tapAction is NotificationTapAction.OpenApp)
    }

    @Test
    fun `parseMessage falls back to localized defaults when message is blank`() {
        val parsed = NotificationPayloadParser.parseMessage(
            notificationTitle = null,
            notificationBody = "   ",
            data = emptyMap(),
            language = AppLanguage.ENGLISH,
            defaultTitle = "Jhotpot Hisab Update",
            defaultBody = "An update is available."
        )

        assertEquals("Jhotpot Hisab Update", parsed.title)
        assertEquals("An update is available.", parsed.body)
    }

    @Test
    fun `resolveTapAction returns OpenApp when no Play Store URL is present in payload`() {
        val action = NotificationPayloadParser.resolveTapAction(
            mapOf("open_target" to "play_store")
        )
        assertEquals(NotificationTapAction.OpenApp, action)
    }

    @Test
    fun `resolveTapAction returns OpenPlayStore for official HTTPS Play Store listing URL`() {
        val url = "https://play.google.com/store/apps/details?id=com.cavelen.jhotpothisab"
        val action = NotificationPayloadParser.resolveTapAction(
            mapOf("play_store_url" to url)
        )
        assertEquals(NotificationTapAction.OpenPlayStore(url), action)
    }

    @Test
    fun `resolveTapAction returns OpenPlayStore for market details URL`() {
        val url = "market://details?id=com.cavelen.jhotpothisab"
        val action = NotificationPayloadParser.resolveTapAction(
            mapOf("update_url" to url)
        )
        assertEquals(NotificationTapAction.OpenPlayStore(url), action)
    }

    @Test
    fun `resolveTapAction respects explicit open_target app override`() {
        val action = NotificationPayloadParser.resolveTapAction(
            mapOf(
                "open_target" to "app",
                "play_store_url" to "https://play.google.com/store/apps/details?id=com.cavelen.jhotpothisab"
            )
        )
        assertEquals(NotificationTapAction.OpenApp, action)
    }

    @Test
    fun `validatePlayStoreUrl rejects APK downloads and non-Play-Store domains`() {
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("https://example.com/jhotpot.apk"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("https://evil.example.com/update"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("http://play.google.com/store/apps/details?id=com.cavelen.jhotpothisab"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("javascript:alert(1)"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("file:///sdcard/app.apk"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl(""))
    }

    @Test
    fun `validatePlayStoreUrl rejects userinfo ports fragments backslashes and invalid package ids`() {
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("https://evil.com@play.google.com/store/apps/details?id=com.cavelen.jhotpothisab"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("https://play.google.com:8443/store/apps/details?id=com.cavelen.jhotpothisab"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("https://play.google.com/store/apps/details?id=com.cavelen.jhotpothisab#spoof"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("https://play.google.com/store/apps/details?foo=bar"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("https://play.google.com/store/apps/evil?id=com.cavelen.jhotpothisab"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("https://play.google.com\\@evil.com/store/apps/details?id=com.cavelen.jhotpothisab"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("market://details?id=bad"))
        assertNull(NotificationPayloadParser.validatePlayStoreUrl("https://play.google.com/store/apps/details?id=com.cavelen.jhotpothisab\n"))
    }
}
