interface I {
    fun hashCode(i: Int): Int
}

class A : I {
    override fun equals(other: Any?): Boolean { return super.equals(other) }
    override fun hashCode(i: Int): Int { return super.hashCode() }
}
