fun foo() {
    listOf<Pair<Int, Int>>().flatMap { (left, right) -> listOf(left, right) }
}
fun bar() {
    listOf<Pair<Int, Int>>().flatMap { (right, _) -> listOf(right) }
}
