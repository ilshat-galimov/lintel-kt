fun f() {
    var i = 0
    i = i-- // invalid
    i = 1 + i++ // invalid
    i = i++ + 1 // invalid
}
