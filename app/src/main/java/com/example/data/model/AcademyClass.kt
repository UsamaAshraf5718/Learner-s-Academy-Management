package com.example.data.model

data class ClassCategory(
    val categoryName: String,
    val isNestedGroup: Boolean,
    val classes: List<String>
)

object AcademyClasses {
    val MATRIC_CLASSES = listOf(
        "Pre 9th",
        "Pre 9th (Sci-Computer)",
        "Pre 9th (Sci-Bio)",
        "Class 9 (Sci-Computer Tech)",
        "Class 9 (Sci-Computer)",
        "Class 9 (Sci-Bio)",
        "Class 9 (Arts)",
        "Class 10 (Sci-Computer Tech)",
        "Class 10 (Sci-Computer)",
        "Class 10 (Sci-Bio)",
        "Class 10 (Arts)"
    )

    val INTER_CLASSES = listOf(
        "FSC Pre-Engineering",
        "FSC Pre-Medical",
        "ICS",
        "FA (IT)",
        "FA"
    )

    val JUNIOR_CLASSES = listOf(
        "Nursery",
        "Prep",
        "Class 1",
        "Class 2",
        "Class 3",
        "Class 4",
        "Class 5",
        "Class 6",
        "Class 7",
        "Class 8"
    )

    val CATEGORIES = listOf(
        ClassCategory(
            categoryName = "Primary & Middle",
            isNestedGroup = false,
            classes = JUNIOR_CLASSES
        ),
        ClassCategory(
            categoryName = "Matric",
            isNestedGroup = true,
            classes = MATRIC_CLASSES
        ),
        ClassCategory(
            categoryName = "Inter",
            isNestedGroup = true,
            classes = INTER_CLASSES
        )
    )

    val ALL_CLASSES: List<String> = JUNIOR_CLASSES + MATRIC_CLASSES + INTER_CLASSES

    val FILTER_OPTIONS: List<String> = listOf("All", "Matric", "Inter") + ALL_CLASSES

    fun getCategoryForClass(className: String): String {
        return when {
            MATRIC_CLASSES.any { it.equals(className, ignoreCase = true) } ||
            className.contains("Pre 9", ignoreCase = true) ||
            className.contains("Pre-9", ignoreCase = true) ||
            className.contains("Class 9", ignoreCase = true) ||
            className.contains("Class 10", ignoreCase = true) ||
            className.equals("Matric", ignoreCase = true) -> "Matric"

            INTER_CLASSES.any { it.equals(className, ignoreCase = true) } ||
            className.contains("FSC", ignoreCase = true) ||
            className.contains("ICS", ignoreCase = true) ||
            className.contains("FA", ignoreCase = true) ||
            className.equals("Inter", ignoreCase = true) -> "Inter"

            else -> "Primary & Middle"
        }
    }

    fun matchesFilter(studentClass: String, filter: String): Boolean {
        if (filter.equals("All", ignoreCase = true)) return true
        if (filter.equals("Matric", ignoreCase = true)) {
            return MATRIC_CLASSES.any { it.equals(studentClass, ignoreCase = true) } ||
                    studentClass.contains("Pre 9", ignoreCase = true) ||
                    studentClass.contains("Pre-9", ignoreCase = true) ||
                    studentClass.contains("Class 9", ignoreCase = true) ||
                    studentClass.contains("Class 10", ignoreCase = true) ||
                    studentClass.equals("Matric", ignoreCase = true)
        }
        if (filter.equals("Inter", ignoreCase = true)) {
            return INTER_CLASSES.any { it.equals(studentClass, ignoreCase = true) } ||
                    studentClass.contains("FSC", ignoreCase = true) ||
                    studentClass.contains("ICS", ignoreCase = true) ||
                    studentClass.contains("FA", ignoreCase = true) ||
                    studentClass.equals("Inter", ignoreCase = true)
        }
        return studentClass.equals(filter, ignoreCase = true)
    }
}
