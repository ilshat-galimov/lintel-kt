fun f() {
    System.gc()
    Runtime.getRuntime().gc()
    System.runFinalization()
}
