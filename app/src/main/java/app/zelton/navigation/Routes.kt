package app.zelton.navigation

object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val EXPLORE = "explore?q={q}&category={category}"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val TOOL = "tool/{toolId}"

    fun explore(query: String = "", category: String = "") = "explore?q=${UriQuery.encode(query)}&category=$category"
    fun tool(toolId: String) = "tool/$toolId"

    object UriQuery {
        fun encode(value: String): String = java.net.URLEncoder.encode(value, "UTF-8")
        fun decode(value: String): String = java.net.URLDecoder.decode(value, "UTF-8")
    }
}
