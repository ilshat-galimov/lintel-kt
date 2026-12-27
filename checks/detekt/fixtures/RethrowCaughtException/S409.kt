fun f() {
    try {
    } catch (e: IllegalStateException) {
        throw IllegalArgumentException(e)
    }
}
