fun test(throwable: Throwable) {
    val s = ""
    if (throwable !is NumberFormatException) throw IllegalArgumentException(s)
}
