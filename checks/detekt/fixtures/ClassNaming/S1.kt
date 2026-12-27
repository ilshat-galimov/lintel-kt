abstract class AbstractClass {
    abstract fun foo()
}
val foo = object : AbstractClass() {
    override fun foo() {}
}
