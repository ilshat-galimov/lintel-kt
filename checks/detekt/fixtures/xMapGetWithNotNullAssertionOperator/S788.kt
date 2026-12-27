fun f() {
    val map = emptyMap<Any, Any>()
    map["key"]!!
    map.get("key")!!
    map["key"]
    map.getValue("k")
    map["a"]!!.toString()
}
