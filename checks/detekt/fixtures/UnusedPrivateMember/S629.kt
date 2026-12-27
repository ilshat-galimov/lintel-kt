interface I {
    operator fun invoke(): String
}
class A : I {
    override operator fun invoke() = "A"
}
