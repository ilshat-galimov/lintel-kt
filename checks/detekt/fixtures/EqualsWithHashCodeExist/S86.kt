interface I {
    fun equals(other: Any?, i: Int): Boolean
}

class A : I {
    override fun equals(other: Any?, i: Int): Boolean { return super.equals(other) }
    override fun hashCode(): Int { return super.hashCode() }
}
