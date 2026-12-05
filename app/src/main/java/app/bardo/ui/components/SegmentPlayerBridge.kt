package app.bardo.ui.components

/**
 * What the page of [YouTubeEmbed.segmentHtml] tells the app (as `window.Bardo` in the page).
 * The page calls these from the web view's own thread; [YouTubeSegmentPlayer] moves them to the screen.
 */
interface SegmentPlayerBridge {
    /** The player loaded and is about to play. */
    fun ready(value: Int)

    /** The video started playing (the picture should be moving now). */
    fun playing(value: Int)

    /** The stretch was played to its end. */
    fun ended(value: Int)

    /** YouTube's error code (101/150: the owner does not allow other apps; -1: no internet). */
    fun error(code: Int)
}
