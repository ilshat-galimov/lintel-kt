fun jumpsInNestedLoops() {
    for (i in 1..10) {
        if (i > 5) break
        // jump statements of the inner loop must not be counted in the outer loop
        while (i < 3) {
            if (i > 1) continue
        }
    }
}
