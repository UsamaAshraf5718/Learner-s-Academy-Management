package com.example.util

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
) {
    companion object {
        fun success() = ValidationResult(isValid = true, errorMessage = null)
        fun error(message: String) = ValidationResult(isValid = false, errorMessage = message)
    }
}

object ValidationUtils {

    /**
     * Validates student full name.
     * Must not be blank, minimum 3 characters, and contains valid alphabetical characters.
     */
    fun validateStudentName(name: String): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.isBlank() -> ValidationResult.error("Student name is required")
            trimmed.length < 3 -> ValidationResult.error("Name must be at least 3 characters")
            !trimmed.any { it.isLetter() } -> ValidationResult.error("Name must contain letters")
            else -> ValidationResult.success()
        }
    }

    /**
     * Validates roll number.
     * Must not be blank and at least 2 characters.
     */
    fun validateRollNumber(rollNumber: String): ValidationResult {
        val trimmed = rollNumber.trim()
        return when {
            trimmed.isBlank() -> ValidationResult.error("Roll number is required")
            trimmed.length < 2 -> ValidationResult.error("Roll number must be at least 2 characters")
            else -> ValidationResult.success()
        }
    }

    /**
     * Validates father/guardian name.
     */
    fun validateGuardianName(name: String, isRequired: Boolean = false): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.isBlank() -> if (isRequired) ValidationResult.error("Guardian name is required") else ValidationResult.success()
            trimmed.length < 3 -> ValidationResult.error("Guardian name must be at least 3 characters")
            !trimmed.any { it.isLetter() } -> ValidationResult.error("Guardian name must contain letters")
            else -> ValidationResult.success()
        }
    }

    /**
     * Validates Pakistani contact/WhatsApp mobile number.
     * Accepts formats like: 03001234567, 0300 1234567, 0300-1234567, +923001234567, 03xx xxxxxxx
     */
    fun validatePhoneNumber(phone: String, isRequired: Boolean = true, fieldName: String = "Phone number"): ValidationResult {
        val trimmed = phone.trim()
        if (trimmed.isBlank()) {
            return if (isRequired) ValidationResult.error("$fieldName is required") else ValidationResult.success()
        }

        // Clean digits only
        val digitsOnly = trimmed.replace(Regex("[^0-9+]"), "")
        val rawDigits = digitsOnly.removePrefix("+92").removePrefix("92")
        val standardDigits = if (rawDigits.startsWith("0")) rawDigits.removePrefix("0") else rawDigits

        // Pakistani mobile numbers are 10 digits without leading 0/prefix (e.g. 3001234567)
        return when {
            standardDigits.length != 10 -> {
                ValidationResult.error("$fieldName must be an 11-digit mobile number (e.g. 03001234567)")
            }
            !standardDigits.startsWith("3") -> {
                ValidationResult.error("$fieldName should start with 03xx (e.g. 0300, 0321)")
            }
            else -> ValidationResult.success()
        }
    }

    /**
     * Validates base monthly fee.
     * Must be a positive numeric amount.
     */
    fun validateBaseFee(feeStr: String): ValidationResult {
        val trimmed = feeStr.trim()
        if (trimmed.isBlank()) return ValidationResult.error("Base monthly fee is required")
        val amount = trimmed.toDoubleOrNull() ?: return ValidationResult.error("Please enter a valid numeric amount")
        return when {
            amount <= 0 -> ValidationResult.error("Base fee must be greater than PKR 0")
            amount > 100000 -> ValidationResult.error("Base fee exceeds maximum allowed limit (PKR 100,000)")
            else -> ValidationResult.success()
        }
    }

    /**
     * Validates discount amount and concession reason.
     */
    fun validateDiscount(
        hasDiscount: Boolean,
        discountStr: String,
        baseFee: Double,
        reason: String
    ): ValidationResult {
        if (!hasDiscount) return ValidationResult.success()

        val trimmed = discountStr.trim()
        if (trimmed.isBlank()) return ValidationResult.error("Discount amount is required when enabled")
        val amount = trimmed.toDoubleOrNull() ?: return ValidationResult.error("Enter a valid discount number")

        return when {
            amount < 0 -> ValidationResult.error("Discount cannot be negative")
            amount > baseFee -> ValidationResult.error("Discount (PKR $amount) cannot exceed base fee (PKR $baseFee)")
            reason.isBlank() -> ValidationResult.error("Please specify a reason or category for the discount")
            else -> ValidationResult.success()
        }
    }

    /**
     * Validates payment record entry.
     */
    fun validateFeePayment(
        isGap: Boolean,
        gapReason: String,
        isPaid: Boolean,
        amountDueStr: String,
        amountPaidStr: String,
        paymentDate: String,
        paymentMethod: String,
        customMethod: String,
        receiptNumber: String
    ): ValidationResult {
        if (isGap) {
            val trimmedReason = gapReason.trim()
            return if (trimmedReason.length < 3) {
                ValidationResult.error("Please provide a valid reason for session leave / gap (minimum 3 characters)")
            } else {
                ValidationResult.success()
            }
        }

        val dueAmount = amountDueStr.toDoubleOrNull()
            ?: return ValidationResult.error("Enter a valid numeric amount due")
        if (dueAmount < 0) return ValidationResult.error("Amount due cannot be negative")

        if (isPaid) {
            val paidAmount = amountPaidStr.toDoubleOrNull()
                ?: return ValidationResult.error("Enter a valid numeric amount paid")
            if (paidAmount <= 0) {
                return ValidationResult.error("Amount paid must be greater than PKR 0 when marked as paid")
            }
            if (paymentDate.trim().isBlank()) {
                return ValidationResult.error("Payment date is required")
            }
            if (paymentMethod.equals("Others", ignoreCase = true) && customMethod.trim().isBlank()) {
                return ValidationResult.error("Please specify the payment method name")
            }
            if (receiptNumber.trim().isBlank()) {
                return ValidationResult.error("Receipt reference number is required")
            }
        }

        return ValidationResult.success()
    }
}
