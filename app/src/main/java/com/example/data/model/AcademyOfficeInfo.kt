package com.example.data.model

data class AcademyOfficeInfo(
    val academyName: String = "The Learner's Academy Chack Ayia",
    val principalName: String = "Academy Principal",
    val officePhone: String = "0300-1234567",
    val officeWhatsapp: String = "0300-1234567",
    val officeEmail: String = "office@learnersacademy.com",
    val academyAddress: String = "Chack Ayia",
    val officeTimings: String = "8:00 AM - 2:00 PM (Mon - Sat)"
) {
    val whatsappNumber: String
        get() = officeWhatsapp

    val campusAddress: String
        get() = academyAddress

    val contactNotes: String
        get() = officeTimings

    val effectiveOfficePhone: String
        get() = officePhone.ifBlank { "0300-1234567" }

    val effectiveWhatsappNumber: String
        get() = (if (officeWhatsapp.isNotBlank()) officeWhatsapp else officePhone).ifBlank { "0300-1234567" }
}

