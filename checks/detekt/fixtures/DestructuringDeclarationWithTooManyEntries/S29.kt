fun testFun() {
    data class ManyElements(val a: Int, val b: Int, val c: Int, val d: Int)

    val items = listOf(ManyElements(1, 2, 3, 4))
    items.forEach { (a, b, c, d) ->
        println(a)
        println(b)
        println(c)
        println(d)
    }
}
