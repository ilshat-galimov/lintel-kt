fun tryToCastOrThrow(list: List<*>) : LinkedList<*> {
    val subclass = list as? LinkedList
        ?: throw IllegalArgumentException("List is not a LinkedList")
    return subclass
}
