package com.example

import com.example.data.model.FeeRecord
import com.example.data.model.Student
import com.example.util.EnrollmentHelper
import com.example.util.isEnrolledForMonth
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testBulkPaymentFeeCalculation() {
    val students = listOf(
      Student(id = 1, name = "Ali Khan", rollNumber = "101", gradeClass = "Pre 9th", monthlyFee = 2500.0, contactNumber = "03001234567", guardianName = "Khan Sr"),
      Student(id = 2, name = "Sara Ahmed", rollNumber = "102", gradeClass = "Class 10", monthlyFee = 3000.0, contactNumber = "03007654321", guardianName = "Ahmed Sr"),
      Student(id = 3, name = "Bilal Tariq", rollNumber = "103", gradeClass = "Class 8", monthlyFee = 2000.0, contactNumber = "03009988776", guardianName = "Tariq Sr")
    )

    val totalExpectedBulkSum = students.sumOf { it.monthlyFee }
    assertEquals(7500.0, totalExpectedBulkSum, 0.001)
  }

  @Test
  fun testStudentEnrollmentFiltering() {
    // Student enrolled on 15 July 2026
    val student = Student(
      id = 1,
      name = "Zaid Ali",
      rollNumber = "104",
      gradeClass = "Pre 9th (Sci-Computer/Bio)",
      monthlyFee = 3000.0,
      baseFee = 3500.0,
      discountAmount = 500.0,
      discountReason = "Merit Concession",
      admissionDate = "15 Jul 2026",
      contactNumber = "03001234567",
      whatsappNumber = "03001234567",
      address = "Chack Ayia",
      guardianName = "Ali Sr"
    )

    // Months before July (1..6) should NOT be enrolled
    for (m in 1..6) {
      assertFalse("Month $m should not be enrolled for July admission", student.isEnrolledForMonth("2026", m))
    }

    // Months from July onwards (7..12) MUST be enrolled
    for (m in 7..12) {
      assertTrue("Month $m should be enrolled for July admission", student.isEnrolledForMonth("2026", m))
    }

    assertEquals(6, EnrollmentHelper.getEnrolledMonthsCount(student.admissionDate, "2026"))
  }

  @Test
  fun testStudentEffectiveWhatsappAndDiscount() {
    val studentWithWA = Student(
      name = "Hassan",
      rollNumber = "105",
      gradeClass = "Pre 9th",
      monthlyFee = 2200.0,
      baseFee = 2500.0,
      discountAmount = 300.0,
      discountReason = "Sibling discount",
      guardianName = "Parent",
      contactNumber = "03001111111",
      whatsappNumber = "03002222222"
    )

    assertTrue(studentWithWA.hasDiscount)
    assertEquals("03002222222", studentWithWA.effectiveWhatsappNumber)

    val studentNoWA = studentWithWA.copy(whatsappNumber = "")
    assertEquals("03001111111", studentNoWA.effectiveWhatsappNumber)
  }

  @Test
  fun testFeeRecordCopyPaid() {
    val record = FeeRecord(
      studentId = 1,
      academicYear = "2026",
      monthIndex = 8,
      monthName = "August",
      isPaid = false,
      amountDue = 2500.0,
      amountPaid = 0.0
    )

    val paidRecord = record.copy(
      isPaid = true,
      amountPaid = record.amountDue,
      paymentDate = "20 Aug 2026",
      paymentMethod = "Cash",
      receiptNumber = "REC-2608-1234"
    )

    assertTrue(paidRecord.isPaid)
    assertEquals(2500.0, paidRecord.amountPaid, 0.001)
    assertEquals("August", paidRecord.monthName)
  }
}

