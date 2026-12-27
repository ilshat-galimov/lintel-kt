interface Foo<T>
fun <T> Foo(): Foo<T> = object : Foo<T> {}
