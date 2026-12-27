fun f() {
    try {
    } catch (e: IllegalStateException) {
        throw IllegalArgumentException(e)
    } catch (f: Exception) {
        throw IllegalArgumentException("msg", f)
    }
}
