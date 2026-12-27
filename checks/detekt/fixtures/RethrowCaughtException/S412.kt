fun f() {
    try {
    } catch (e: IllegalStateException) {
        print("log") // taking specific action before throwing the exception
        throw e
    }
    try {
    } catch (e: IllegalStateException) {
        print(e.message) // taking specific action before throwing the exception
        throw e
    }
}
