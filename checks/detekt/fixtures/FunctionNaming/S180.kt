class C : I {
    override fun SHOULD_NOT_BE_FLAGGED() {}
}
interface I { @Suppress("FunctionNaming") fun SHOULD_NOT_BE_FLAGGED() }
