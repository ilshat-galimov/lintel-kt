fun x() {
    try {
    } catch (e: IllegalStateException) {
        throw IllegalArgumentException(e)
    }
}
