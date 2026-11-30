package app.bganalyzer.mongo

/**
 * Turns a connection failure into text for the screen. The MongoDB address contains the password,
 * so anything that looks like an address is cut out of the message before it is shown.
 */
object ConnectionErrors {
    private val address = Regex("""mongodb(\+srv)?://\S+""")
    /** A Nightscout access token travels in the query of a REST address. */
    private val token = Regex("""([?&]token=)[^&\s]+""")

    fun describe(error: Throwable): String {
        val causes = generateSequence(error) { it.cause }.take(6).toList()
        val text = causes.mapNotNull { it.message?.takeIf(String::isNotBlank) }.distinct().joinToString("\n")
            .ifBlank { error.javaClass.simpleName }
        return plain(text) ?: redact(text)
    }

    /** The driver's "no server found" report is a page of internal state; say what it means instead. Null for other errors. */
    private fun plain(text: String): String? = when {
        !text.contains("Timed out while waiting for a server") -> null
        text.contains("Authentication", ignoreCase = true) -> "The database refused the login. Check the user name and password in the address."
        text.contains("ENETUNREACH") || text.contains("Network is unreachable") ->
            "Could not reach the database: this network has no working route to it. Try another network, or use the REST source."
        text.contains("UnknownHost") -> "Could not find the database server's name. Check the address and the phone's internet connection."
        else -> "Could not reach the database in time. Check the phone's internet connection. If the database is on MongoDB Atlas, check that its network access list allows your current IP address."
    }

    fun redact(text: String): String = token.replace(address.replace(text, "mongodb://(address hidden)"), "$1(hidden)")
}
