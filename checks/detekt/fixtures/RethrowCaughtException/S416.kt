fun f() {
    try {
    } catch (e: IllegalStateException) {
        print(e)
    } catch (e: Exception) {
        throw e
    }
}
