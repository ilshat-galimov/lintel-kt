class MyTooGenericException : RuntimeException()

fun f() {
    try {
        throw Throwable()
    } catch (myIgnore: MyTooGenericException) {
        throw Error()
    }
}
