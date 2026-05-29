package com.example.mobile_lazada_ph

import android.view.View
import android.widget.EditText

data class RegistrationForm(
    val fullName: String,
    val email: String,
    val phone: String,
    val password: String,
    val confirmPassword: String
) {
    fun validationError(): String? {
        if (fullName.length < 2) return "Enter your full name."
        if (!email.contains("@") || !email.contains(".")) return "Enter a valid email address."
        if (phone.length < 10) return "Enter a valid phone number."
        if (password.length < 6) return "Password must be at least 6 characters."
        if (password != confirmPassword) return "Passwords do not match."
        return null
    }
}

fun View.registrationForm(): RegistrationForm {
    return RegistrationForm(
        fullName = findViewById<EditText>(R.id.register_name).text.toString().trim(),
        email = findViewById<EditText>(R.id.register_email).text.toString().trim(),
        phone = findViewById<EditText>(R.id.register_phone).text.toString().trim(),
        password = findViewById<EditText>(R.id.register_password).text.toString(),
        confirmPassword = findViewById<EditText>(R.id.register_confirm_password).text.toString()
    )
}
