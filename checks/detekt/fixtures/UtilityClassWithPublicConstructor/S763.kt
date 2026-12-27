class UtilityClassWithPrimaryPrivateConstructorOk private constructor() {
    companion object {
        val C = 0
    }
}

class UtilityClassWithPrimaryInternalConstructorOk internal constructor() {
    companion object {
        val C = 0
    }
}

@Suppress("ConvertSecondaryConstructorToPrimary", "RedundantSuppression")
class UtilityClassWithSecondaryConstructorOk {
    private constructor()

    companion object {
        val C = 0
    }
}

@Suppress("ConvertSecondaryConstructorToPrimary", "RedundantSuppression")
class NoUtilityClassBecauseOfInterface : InterfaceWithCompanionObject {
    constructor()

    companion object {
        val C = 0
    }
}

open class UtilityClassesNegativeParent(val i: Int)
@Suppress("ConvertSecondaryConstructorToPrimary", "RedundantSuppression")
class NoUtilityClassBecauseOfInheritance : UtilityClassesNegativeParent {
    constructor(i: Int) : super(i)

    companion object {
        val C = 0
    }
}

class NoUtilityClasses {
    private val i = 0

    class EmptyClass1 {}
    class EmptyClass2

    @Suppress("ConvertSecondaryConstructorToPrimary", "RedundantSuppression")
    class ClassWithSecondaryConstructor {
        constructor()
    }

    class ClassWithInstanceFunc {

        fun f() {}

        companion object {
            val C = 0
        }
    }

    class ClassWithPrimaryConstructorParameter1(val i: Int) {

        companion object {
            val C = 0
        }
    }

    class ClassWithPrimaryConstructorParameter2 constructor(val i: Int) {

        companion object {
            val C = 0
        }
    }

    @Suppress("ConvertSecondaryConstructorToPrimary", "RedundantSuppression")
    class ClassWithSecondaryConstructorParameter {

        constructor(i: Int)

        companion object {
            val C = 0
        }
    }

    companion object {
        val C = 0
    }
}

interface InterfaceWithCompanionObject {
    companion object {
        val C = 0
    }
}

interface SomeInterface
class SomeImplementation : SomeInterface
class NotUtilityClass : SomeInterface by SomeImplementation() {
    // Issue#682 - Class with delegate is no utility class
    companion object {
        val C = 0
    }
}
