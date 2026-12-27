fun f(a: Boolean, l: List<Int>) {
    if (a) {}
    if (a) { } else { }
    if (a) ;
    if (a) 1 else {}
    if (a);
    for (i in l) {}
    while (a) {}
    do {} while (a)
    try {} catch (e: Exception) {} finally {}
    try { } catch (ignored: Exception) { }
    try { f(a, l) } catch (e: Exception) { /* c */ }
    for (i in l) { // c
    }
}
