class C : I {
    override val SHOULD_NOT_BE_FLAGGED = "banana"
}
interface I : I2 {
    override val SHOULD_NOT_BE_FLAGGED: String
}
interface I2 {
    @Suppress("VariableNaming") val SHOULD_NOT_BE_FLAGGED: String
}
