class Test {
    private var runningId: Long = 0

    fun getId(): Long {
        var runningId: Long = 0
        return runningId++
    }
}

class Foo(var i: Int = 0) {
    fun foo(): Int {
        var i = 0
        return i++
    }
}
