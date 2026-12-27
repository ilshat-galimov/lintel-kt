class NestedClasses {

    private val i = 0

    class InnerClass {

        class NestedInnerClass {

            fun nestedMethod() {
                fun nestedLocalMethod() {
                    println()
                }
                nestedLocalMethod()
            }
        }
    }
}

/**
 * Top level members must be skipped for LargeClass rule
 */
val aTopLevelPropertyOfNestedClasses = 0
