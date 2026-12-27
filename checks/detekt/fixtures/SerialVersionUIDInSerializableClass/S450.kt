import java.io.Serializable

class C : Serializable {
    companion object {
        private const val serialVersionUUID = 1L
    }

    object NestedIncorrectSerialVersionUID : Serializable {
        private val serialVersionUUID = 1L
    }
}
