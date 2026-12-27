fun unsafeRunSync(): A =
    foo.fold({ throw IllegalArgumentException("message") }, ::identity)
