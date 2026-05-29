package com.example.mobile_lazada_ph

import android.view.View
import android.widget.EditText

internal fun EditText.clearValidationError() {
    error = null
}

internal fun EditText.requireMinimumLength(message: String, minLength: Int): Boolean {
    return if (text.toString().trim().length >= minLength) {
        clearValidationError()
        true
    } else {
        error = message
        requestFocus()
        false
    }
}

internal fun EditText.requireEmail(message: String): Boolean {
    val value = text.toString().trim()
    return if (value.contains("@") && value.contains(".")) {
        clearValidationError()
        true
    } else {
        error = message
        requestFocus()
        false
    }
}

internal fun EditText.requireOptionalEmail(message: String): Boolean {
    val value = text.toString().trim()
    return if (value.isBlank() || (value.contains("@") && value.contains("."))) {
        clearValidationError()
        true
    } else {
        error = message
        requestFocus()
        false
    }
}

internal fun EditText.requirePhone(message: String, minLength: Int = 10): Boolean {
    val digits = text.toString().filter { it.isDigit() }
    return if (digits.length >= minLength) {
        clearValidationError()
        true
    } else {
        error = message
        requestFocus()
        false
    }
}

internal fun EditText.requirePositiveLong(message: String): Boolean {
    val value = text.toString().trim().toLongOrNull()
    return if (value != null && value > 0) {
        clearValidationError()
        true
    } else {
        error = message
        requestFocus()
        false
    }
}

internal fun EditText.requireNonNegativeLong(message: String): Boolean {
    val value = text.toString().trim().toLongOrNull()
    return if (value != null && value >= 0) {
        clearValidationError()
        true
    } else {
        error = message
        requestFocus()
        false
    }
}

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

internal fun View.validateRegistrationForm(): Boolean {
    val name = findViewById<EditText>(R.id.register_name)
    val email = findViewById<EditText>(R.id.register_email)
    val phone = findViewById<EditText>(R.id.register_phone)
    val password = findViewById<EditText>(R.id.register_password)
    val confirmPassword = findViewById<EditText>(R.id.register_confirm_password)

    listOf(name, email, phone, password, confirmPassword).forEach { it.clearValidationError() }
    if (!name.requireMinimumLength("Enter your full name.", 2)) return false
    if (!email.requireEmail("Enter a valid email address.")) return false
    if (!phone.requirePhone("Enter a valid phone number.")) return false
    if (!password.requireMinimumLength("Password must be at least 6 characters.", 6)) return false
    if (password.text.toString() != confirmPassword.text.toString()) {
        confirmPassword.error = "Passwords do not match."
        confirmPassword.requestFocus()
        return false
    }
    confirmPassword.clearValidationError()
    return true
}
