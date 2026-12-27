fun x() {
    try {
    } finally {
        if (1 == 1) {
            throw IllegalArgumentException()
        }
    }
}
