import kotlin.SinceKotlin
class Test {
    @SinceKotlin("1.0.0")
    fun someIgnoredFun(): String {
        return "I am a constant"
    }
}
