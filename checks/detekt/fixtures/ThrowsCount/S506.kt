override fun f3(x: Int) { // does not report overridden function
    when (x) {
        1 -> throw IOException()
        2 -> throw IOException()
        3 -> throw IOException()
    }
}
