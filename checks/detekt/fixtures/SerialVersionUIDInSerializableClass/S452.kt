import java.io.Serializable

class A : Serializable {
    class B : Serializable {
        companion object {
            private val serialVersionUID = 1L
        }
    }

    companion object {
        private val serialVersionUID = 1L
    }
}
