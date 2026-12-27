@Retention(AnnotationRetention.SOURCE)
@StringDef(
    Gender.MALE,
    Gender.FEMALE
)
annotation class Gender {
    companion object {
        const val MALE = "male"
        const val FEMALE = "female"
    }
}
