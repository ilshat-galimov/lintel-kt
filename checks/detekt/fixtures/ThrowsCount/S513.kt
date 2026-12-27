fun test(x: Int): Int {
    when (x) {
        5 -> println("x=5")
        4 -> throw Exception()
    }
    val y = x ?: throw Exception()
    throw Exception()
}
