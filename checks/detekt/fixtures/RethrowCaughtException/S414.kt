fun f() {
    try {
    } catch (e: IllegalStateException) {
        throw e
    } catch (e: Exception) {
        print(e)
        throw e
    }
}
