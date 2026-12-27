class A {
    private lateinit var e: Exception
    fun f() {
        try {
        } catch (e: IllegalStateException) {
            throw this.e
        }
    }
}
