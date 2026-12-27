fun f() {
    try {
    } catch (e: IllegalStateException) {
        throw e
    } catch (e: Exception) {
        // some comment
        throw e
    }
}
