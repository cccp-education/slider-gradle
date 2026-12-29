package slider.dev

/**
 * Browser live-reload snippet for the slider dev server. The script opens an
 * SSE connection to [EVENT_PATH] and reloads the page when the server
 * broadcasts `reload` after a targeted rebuild.
 */
public object DevLiveReload {
    public const val EVENT_PATH: String = "/__slider_dev/events"
    public const val MARKER: String = "slider-dev-live-reload"
    public const val RELOAD_EVENT: String = "data: reload\n\n"

    public val script: String =
        """
        <script id="$MARKER">
        (function () {
          if (typeof EventSource === 'undefined') return;
          var source = new EventSource('$EVENT_PATH');
          source.onmessage = function (event) {
            if (event.data === 'reload') window.location.reload();
          };
        })();
        </script>
        """.trimIndent()

    public fun inject(html: String): String {
        if (html.contains(MARKER)) return html
        val lower = html.lowercase()
        val bodyClose = lower.lastIndexOf("</body>")
        if (bodyClose < 0) return html + script
        return html.substring(0, bodyClose) + script + "\n" + html.substring(bodyClose)
    }
}
