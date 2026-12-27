@Target(AnnotationTarget.VALUE_PARAMETER)
annotation class CustomAnnotation

class Data constructor(@CustomAnnotation val a: Int)
