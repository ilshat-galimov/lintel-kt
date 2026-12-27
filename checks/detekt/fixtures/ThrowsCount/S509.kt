fun test(x: Int): Int {
    val y = x ?: throw Exception()
    when (x) {
        5 -> println("x=5")
        4 -> throw Exception()
    }
    throw Exception()
}
