fun f() {
    val lambda = { i: Int -> i.toString() }
    val digits = 1234.let { lambda(it) }.toList()
    val flat = listOf(listOf(1), listOf(2)).flatMap { it }
}
