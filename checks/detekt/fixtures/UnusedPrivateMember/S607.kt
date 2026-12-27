class Test {
    private fun unusedFunction(): Int {
        return someOtherUnusedFunction()
    }

    private fun someOtherUnusedFunction() {
        println("Never used")
    }
}
