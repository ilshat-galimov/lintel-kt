fun f() {
    try {
    } catch (e: IllegalStateException) {
        throw e
        print("log")
    }
}
