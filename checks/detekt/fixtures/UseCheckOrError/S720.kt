private fun missing(): Nothing {
    if  (cause != null) {
        throw IllegalStateException("message", cause)
    }
}
