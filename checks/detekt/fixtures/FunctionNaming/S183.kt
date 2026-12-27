class C : I {
    override fun SHOULD_BE_FLAGGED() {
        fun SHOULD_BE_FLAGGED() {}
    }
}
interface I { @Suppress("FunctionNaming") fun SHOULD_BE_FLAGGED() }
