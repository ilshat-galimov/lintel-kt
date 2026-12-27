fun test(element: Int) {
    val cast = if (element is Number) {
        element
    } else {
        String()
    }
}
