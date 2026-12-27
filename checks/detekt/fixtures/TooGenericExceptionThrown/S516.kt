fun f() {
    try {
        throw Throwable()
    } catch (caught: Exception) {
        throw Error()
    }
}
