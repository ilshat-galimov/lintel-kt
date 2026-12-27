fun test(element: Int) {
    val cast = if (element !is Number) {
        null
    } else {
        element
    }
}
