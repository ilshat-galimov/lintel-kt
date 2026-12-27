fun whenOrThrow(item : List<*>) = when(item) {
    is ArrayList<*> -> 1
    is LinkedList<*> -> 2
    else -> throw IllegalArgumentException("Not supported List type")
}
