fun x(a: Int) =
    when (a) {
        1 -> doSomething()
        else -> throw IllegalStateException()
    }
