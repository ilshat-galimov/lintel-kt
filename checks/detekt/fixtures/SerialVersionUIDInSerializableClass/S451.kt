import java.io.Serializable

object A : Serializable {
    object B : Serializable {
        private val serialVersionUID = 1L
    }

    private val serialVersionUID = 1L
}
