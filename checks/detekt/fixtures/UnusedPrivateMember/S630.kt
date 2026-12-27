class Test {
    fun f() {
        var number: Int? = 0
        number += 1
        number -= 1
        number *= 1
        number /= 1
        number %= 1
    }
    private operator fun Int?.plus(other: Int) = 1
    private operator fun Int?.minus(other: Int) = 2
    private operator fun Int?.times(other: Int) = 3
    private operator fun Int?.div(other: Int) = 4
    private operator fun Int?.rem(other: Int) = 5
}
