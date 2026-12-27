open class Base1 {
    open fun Base1.equals(other: Any?): Boolean {
        return false
    }
}
class A1 : Base1() {
    override fun Base1.equals(other: Any?): Boolean {
        return true
    }
}
