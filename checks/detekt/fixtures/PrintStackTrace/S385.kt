fun x() {
    try {
    } catch (e: Exception) {
        e.fillInStackTrace()
        val msg = e.message
        fun printStackTrace() {}
        printStackTrace()
    }
}
