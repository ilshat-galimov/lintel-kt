class C : I {
    override fun shouldNotBeFlagged() {
        fun SHOULD_BE_FLAGGED() { }
    }
}
interface I { fun shouldNotBeFlagged() }
