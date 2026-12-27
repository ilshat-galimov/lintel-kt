interface I {
    fun equals(other: Any?, i: Int): Boolean
    fun equals(): Boolean
}

class A : I {
    override fun equals(other: Any?, i: Int): Boolean {
        return super.equals(other)
    }

    override fun equals() = true
}
