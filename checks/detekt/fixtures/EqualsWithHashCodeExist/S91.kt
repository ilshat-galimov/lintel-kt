open class Base1 {
    open fun Base1.hashCode(): Int {
        return 0
    }
}
class A1 : Base1() {
    override fun Base1.hashCode(): Int {
        return 1
    }
}
