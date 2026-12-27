private fun x(a: Int): Nothing {
    doSomething()
    throw IllegalArgumentException("message", cause)
}
