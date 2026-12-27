fun test(x: Int): Int {
    if(x == null) throw Exception()
    when (x) {
        5 -> println("x=5")
        4 -> throw Exception()
    }
    throw Exception()
}
