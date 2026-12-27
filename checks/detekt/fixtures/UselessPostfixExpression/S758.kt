class Test {
    private var runningId: Long = 0

    fun increment() {
        runningId++
    }

    fun getId(): Long {
        return runningId++
    }
}

class Foo(var i: Int = 0) {
    fun getIdAndIncrement(): Int {
        return i++
    }
}
