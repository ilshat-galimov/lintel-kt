val str: String? = ""

fun f1(): String {
    return str!!
}

fun f2(): Int {
    return str!!.count()
}
