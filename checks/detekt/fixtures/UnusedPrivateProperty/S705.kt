private class ClassWithSecondaryConstructor {
    constructor(used: Any, unused: Any) {
        used.toString()
    }

    // this is actually unused, but clashes with the other constructor
    constructor(used: Any)
}
