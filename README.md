# Academy Fee Tracking App

A native Android application designed to simplify and automate student enrollment, fee tracking, reporting, notifications, and other day-to-day administrative tasks for an academy.

The application was developed using **Google AI Studio** with **Firebase integration** and is designed to provide an easy-to-use solution for managing academy fee records digitally.

---

## 📱 About the App

Managing student fees manually can be time-consuming and may lead to errors, missed payments, and difficulty preparing reports.

The **Academy Fee Tracking App** provides a centralized platform where academy administrators can manage student information, record fee payments, monitor unpaid accounts, generate reports, and access useful summaries.

The goal of the application is to make fee management **faster, more organized, and less dependent on manual record keeping**.

---

## ✨ Main Features

### 1. Student Enrollment

Add and manage new students in the academy.

Information can include:

- Student name
- Contact information
- Class/course
- Fee information
- Other relevant student details

---

### 2. Fee Tracking

The application allows administrators to keep track of student fee payments.

Users can:

- Record fee payments
- Mark fee status
- Monitor paid fees
- Identify unpaid fees
- Update fee records
- Review individual student payment information

---

### 3. Monthly Fee Management

The app can be used to manage monthly fee records and monitor payment status.

This helps administrators quickly identify:

- Students who have paid
- Students who have not paid
- Outstanding fees
- Monthly collection information

---

### 4. Monthly and Yearly Reports

The application provides reporting functionality for reviewing academy fee information.

Reports can help summarize:

- Monthly fee collection
- Yearly fee collection
- Paid accounts
- Unpaid accounts
- Overall fee performance

These reports make it easier to understand the academy's financial activity.

---

### 5. Unpaid Fee Notifications

The application includes functionality for sending notifications to accounts with unpaid fees.

This can help reduce the need for manually contacting every student or parent about outstanding payments.

---

### 6. Fee and Performance Summaries

The application can generate summaries from the available fee data.

Summaries can help administrators quickly understand the overall situation without manually checking every student record.

---

### 7. Calling Feature

The app includes a calling feature that can help administrators contact students or parents when necessary.

This can be useful for:

- Unpaid fee reminders
- Important academy communication
- Student-related communication
- Follow-up calls

---

### 8. User-Friendly Dashboard

The application provides a centralized interface for accessing important academy management functions.

The dashboard is designed to make frequently used features easy to access.

---

### 9. Firebase Integration

The application is connected to **Firebase** for backend services.

Firebase can be used to support:

- Authentication
- Cloud data storage
- Secure access
- Application backend functionality

---

### 10. Google Sign-In

The application is designed to support Google Sign-In through Firebase Authentication.

Users can authenticate using their Google account instead of creating and remembering a separate password.

---

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| **Android** | Mobile application platform |
| **Google AI Studio** | AI-assisted application development |
| **Java/Kotlin** | Android application development |
| **Firebase** | Backend and application services |
| **Firebase Authentication** | User authentication |
| **Google Sign-In** | Authentication using Google accounts |
| **Cloud Firestore** | Data storage, where configured |
| **Gradle** | Android build system |
| **Material Design** | User interface and design |

> The exact technologies used may vary depending on the final generated project configuration.

---

## 🏗️ Application Architecture

The general application flow is:

```text
                    ┌───────────────────┐
                    │    Open App       │
                    └─────────┬─────────┘
                              │
                              ▼
                    ┌───────────────────┐
                    │ Authentication    │
                    │ / Login           │
                    └─────────┬─────────┘
                              │
                              ▼
                    ┌───────────────────┐
                    │     Dashboard     │
                    └─────────┬─────────┘
                              │
             ┌────────────────┼────────────────┐
             │                │                │
             ▼                ▼                ▼
      ┌────────────┐   ┌────────────┐   ┌────────────┐
      │  Students  │   │    Fees    │   │  Reports   │
      └────────────┘   └────────────┘   └────────────┘
             │                │                │
             └────────────────┼────────────────┘
                              │
                              ▼
                    ┌───────────────────┐
                    │ Firebase Backend  │
                    └───────────────────┘
📈 Future Improvements

Possible future features include:

Parent accounts
Student profile photos
Advanced search and filtering
Attendance management
Expense tracking
Teacher/staff management
Fee receipt generation
PDF report generation
WhatsApp integration
SMS notifications
Email notifications
Online fee payments
Automated monthly reminders
Dashboard analytics
Multiple academy/branch support
Role-based permissions
Cloud backup
Data export to Excel/CSV
Dark mode improvements
Automatic database backup
Audit logs
🐛 Troubleshooting
Google Sign-In does not work

Check:

Google provider is enabled in Firebase Authentication.
The Android package/application ID matches Firebase.
SHA-1 is registered.
SHA-256 is registered.
The correct google-services.json is being used.
The Web OAuth client ID is correctly configured.
Google Play Services is available.
The application has been rebuilt after configuration changes.
Firebase is not connecting

Check:

Internet connection
Firebase project configuration
google-services.json
Firebase dependencies
Gradle synchronization
Application package ID
Firebase Console configuration
Data is not appearing

Check:

Firebase database configuration
Collection/document names
Firebase Security Rules
Authenticated user's permissions
Network connection
Database read/write code
Firestore console for stored records
🤖 Development with AI

This application was developed with assistance from Google AI Studio.

AI-assisted development was used to help with:

Application structure
UI development
Feature implementation
Code generation
Troubleshooting
Iterative improvements
Firebase integration

However, generated code and features should always be reviewed, tested, and verified by a human developer before being used in production.

💡 Design Philosophy

The application follows a simple principle:

Make academy fee management simple, organized, and efficient.

The app is intended to reduce repetitive manual work while giving administrators quick access to the information they need.

📋 Current Feature Summary
Feature	Status
Student Enrollment	✅
Fee Tracking	✅
Fee Status Management	✅
Monthly Reports	✅
Yearly Reports	✅
Unpaid Account Identification	✅
Notifications	✅
Summary Generation	✅
Calling Feature	✅
Firebase Integration	✅
Google Sign-In	🔧 Configurable/In Progress
Role-Based Access	🔧 Future Enhancement
Online Fee Payment	🔧 Future Enhancement
PDF Receipts	🔧 Future Enhancement
📄 License

This project is intended for use by the academy and its authorized users.

If this project is published publicly, add an appropriate open-source or proprietary license here.

Example:

Copyright © 2026 [Academy Name]

All rights reserved.
👨‍💻 Development

Application: Academy Fee Tracking
Platform: Android
Development: Google AI Studio + Android Studio
Backend: Firebase
Authentication: Firebase Authentication / Google Sign-In

🙏 Acknowledgment

This application was created to solve a real-world academy administration problem by combining AI-assisted development, Android development, and Firebase services.

The project demonstrates how an everyday manual process can be transformed into a centralized digital application.
