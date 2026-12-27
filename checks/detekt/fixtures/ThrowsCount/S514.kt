fun multipleGuards(a: Int?, b: Any?, c: Int?) {
    if(a == null) throw Exception()
    val models = b as? Int ?: throw Exception()
    val position = c?.takeIf { it != -1 } ?: throw Exception()
    if(b !is String) {
        println("b is not a String")
        throw Exception()
    }

    throw Exception()
}
