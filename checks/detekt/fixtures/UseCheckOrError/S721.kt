fun unsafeRunSync(): A =
    unsafeRunTimed(Duration.INFINITE)
        .fold({ throw IllegalStateException("message") }, ::identity)
