fun x() {
    try {
    } catch (e: IllegalStateException) {
        throw IllegalStateException(e)
    }
}
