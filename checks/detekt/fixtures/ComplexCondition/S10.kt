val a = if (5 > 4 && 4 < 6 || (3 < 5 || 2 < 5)) { 42 } else { 24 }

fun complexConditions() {
    while (5 > 4 && 4 < 6 || (3 < 5 || 2 < 5)) {}
    do { } while (5 > 4 && 4 < 6 || (3 < 5 || 2 < 5))
}
