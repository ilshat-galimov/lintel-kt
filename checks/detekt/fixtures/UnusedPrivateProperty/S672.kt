val stuff = object : Iterator<String?> {

    var mutatable: String? = null

    private fun preCall() {
        mutatable = "done"
    }

    override fun next(): String? {
        preCall()
        return mutatable
    }

    override fun hasNext(): Boolean = true
}

fun main(args: Array<String>) {
    println(stuff.next())
    calledFromMain()
}
