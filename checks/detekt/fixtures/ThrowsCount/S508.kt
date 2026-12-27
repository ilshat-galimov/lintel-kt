fun f4(x: String?) {
    val denulled = x ?: throw IOException()
    val int = x?.toInt() ?: throw IOException()
    val double = x?.toDouble() ?: throw IOException()
}
