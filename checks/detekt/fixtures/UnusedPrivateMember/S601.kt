class A {
    companion object {
        private const val MY_CONST = 42
    }

    fun a() {
        Completable.timer(MY_CONST.toLong(), TimeUnit.MILLISECONDS)
                .subscribe()
    }
}
