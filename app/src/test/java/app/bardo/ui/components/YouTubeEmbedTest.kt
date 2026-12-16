package app.bardo.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeEmbedTest {

    @Test
    fun acceptsOnlyElevenCharacterIds() {
        assertTrue(YouTubeEmbed.isValidId("xvmVmaWIlj0"))
        assertTrue(YouTubeEmbed.isValidId("C0JeZ3-69QY"))
        assertTrue(YouTubeEmbed.isValidId("a_b-c_d-e_f"))
        assertFalse(YouTubeEmbed.isValidId(""))
        assertFalse(YouTubeEmbed.isValidId("xvmVmaWIlj"))
        assertFalse(YouTubeEmbed.isValidId("xvmVmaWIlj0x"))
        assertFalse(YouTubeEmbed.isValidId("xvmVma\"Ilj0"))
        assertFalse(YouTubeEmbed.isValidId("https://youtu.be/xvmVmaWIlj0"))
    }

    @Test
    fun theWatchPageIsTheNormalYouTubeAddress() {
        assertEquals("https://www.youtube.com/watch?v=xvmVmaWIlj0", YouTubeEmbed.watchUrl("xvmVmaWIlj0"))
    }

    @Test
    fun thePlayerHasNoFullScreenAndNoRelatedVideosFromOtherChannels() {
        val url = YouTubeEmbed.playerUrl("xvmVmaWIlj0")
        assertTrue(url.startsWith("https://www.youtube-nocookie.com/embed/xvmVmaWIlj0?"))
        assertTrue(url.contains("rel=0"))
        assertTrue(url.contains("fs=0"))
        assertTrue(url.contains("playsinline=1"))
    }

    @Test
    fun thePageSendsTheReferrerYouTubeAsksFor() {
        val html = YouTubeEmbed.html("xvmVmaWIlj0")
        assertTrue(html.contains("<iframe src=\"${YouTubeEmbed.playerUrl("xvmVmaWIlj0")}\""))
        assertTrue(html.contains("referrerpolicy=\"strict-origin\""))
        assertTrue(YouTubeEmbed.BASE_URL.startsWith("https://"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesSomethingThatIsNotAnId() {
        YouTubeEmbed.html("\"><script>alert(1)</script>")
    }

    @Test
    fun theStretchPageUsesYouTubesPlayerApiAndTellsTheApp() {
        val page = YouTubeEmbed.segmentHtml("k7fqfSOpZgA", 0.5, 1.0)
        assertTrue(page.contains("https://www.youtube.com/iframe_api"))
        assertTrue(page.contains("host: 'https://www.youtube-nocookie.com'"))
        assertTrue(page.contains("videoId: 'k7fqfSOpZgA'"))
        assertTrue(page.contains("var START_F = 0.5, END_F = 1.0;"))
        assertTrue(page.contains("var START_S = -1, END_S = -1;"))
        assertTrue(page.contains("tell('ended')"))
    }

    @Test
    fun exactMinutesWinOverTheHalves() {
        val page = YouTubeEmbed.segmentHtml("k7fqfSOpZgA", 0.0, 0.5, startSeconds = 10, endSeconds = 95)
        assertTrue(page.contains("var START_S = 10, END_S = 95;"))
    }

    @Test
    fun `the search for a chord keeps accents and spaces safe in the address`() {
        assertEquals(
            "https://www.youtube.com/results?search_query=acorde+L%C3%A1+menor+viol%C3%A3o+iniciante",
            YouTubeEmbed.searchUrl("acorde Lá menor violão iniciante"),
        )
        assertEquals("https://www.youtube.com/results?search_query=a%26b%3Fc", YouTubeEmbed.searchUrl("a&b?c"))
    }
}
