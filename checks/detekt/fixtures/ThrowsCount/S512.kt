fun test(x: Int): Int {
    when (x) {
        5 -> println("x=5")
        4 -> throw Exception()
    }
    if (x < 4) throw Exception()
    throw Exception()
}
