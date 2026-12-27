interface Foo
private class FooImpl : Foo

fun Foo(): Foo = FooImpl()
