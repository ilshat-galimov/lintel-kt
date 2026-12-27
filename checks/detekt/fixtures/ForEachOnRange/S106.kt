fun test() {
    listOf(1, 2, 3).forEach {
        println(it)
    }
    listOf(1, 2, 3).also { 1..10 }.forEach {
        println(it)
    }
}
