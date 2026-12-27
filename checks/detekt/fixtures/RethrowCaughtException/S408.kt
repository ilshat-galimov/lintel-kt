fun f() {
    try {
    } catch (outer: IllegalStateException) {
        try {
        } catch (inner: IllegalStateException) {
            throw inner
        }
    }
}
