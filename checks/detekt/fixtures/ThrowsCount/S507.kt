import java.io.IOException

fun foo(x: Int) {
    fun bar(x: Int) {
        when (x) {
            1 -> throw IOException()
            2 -> throw IOException()
            3 -> throw IOException()
        }
    }
    return bar(x)
}
