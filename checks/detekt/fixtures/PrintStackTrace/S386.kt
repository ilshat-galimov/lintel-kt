fun x() {
    Thread.dumpStack()

    fun dumpStack() {}
    dumpStack()
}
