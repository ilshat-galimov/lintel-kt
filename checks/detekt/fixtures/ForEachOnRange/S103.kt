fun test() {
    (1..10).forEach {
        println(it)
    }
    (1.rangeTo(10)).forEach {
        println(it)
    }
    @OptIn(ExperimentalStdlibApi::class)
    (1..<10).forEach {
        println(it)
    }
    (1 until 10).forEach {
        println(it)
    }
    (1.until(10)).forEach {
        println(it)
    }
    ((1 until 10).reversed()).forEach {
        println(it)
    }
    (10 downTo 1).forEach {
        println(it)
    }
    (10.downTo(1)).forEach {
        println(it)
    }
    (10 downTo 1 step 2).forEach {
        println(it)
    }
    (10.downTo(1).step(2)).forEach {
        println(it)
    }
    (10.downTo(1).step(2).reversed()).forEach {
        println(it)
    }
    ((10 downTo 1 step 2).reversed()).forEach {
        println(it)
    }
    ((10 downTo 1 step 2).reversed() step 2).forEach {
        println(it)
    }
    (1..10).reversed().forEach { 
        println(it)
    }
    (1..10).reversed().step(2).forEach { 
        println(it)
    }
}
