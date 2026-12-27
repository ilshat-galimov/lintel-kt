class C(val param: String, private val privateParam: String)

class D {
    constructor(param: String) {}
    constructor(param: String, privateParam: String) {}
}
