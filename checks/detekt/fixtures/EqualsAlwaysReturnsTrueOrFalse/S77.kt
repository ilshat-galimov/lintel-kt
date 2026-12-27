open class SuperClass

data class Item(val text: String) : SuperClass() {
    override fun equals(other: Any?): Boolean = (other as? Item)?.text == this.text
    override fun hashCode(): Int = text.hashCode()
}
