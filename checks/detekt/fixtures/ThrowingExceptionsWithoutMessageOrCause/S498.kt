fun test() {
    org.assertj.core.api.Assertions.assertThatIllegalArgumentException().isThrownBy { println() }
}
