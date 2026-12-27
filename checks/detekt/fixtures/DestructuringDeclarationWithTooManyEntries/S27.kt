fun testFun() {
    data class ManyElements(val a: Int, val b: Int, val c: Int, val d: Int)

    val (a, b, c, d) = ManyElements(1, 2, 3, 4)
    println(a)
    println(b)
    println(c)
    println(d)
}
