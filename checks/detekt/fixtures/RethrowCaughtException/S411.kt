fun f() {
    try {
    } catch (e: IllegalStateException) {
        print(e)
    } catch (f: Exception) {
        print(f)
        throw IllegalArgumentException("msg", f)
    }
}
