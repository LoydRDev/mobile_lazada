package com.example.mobile_lazada_ph

import android.view.View
import android.widget.EditText
import android.widget.Toast

// Screens: screen_login.xml, screen_register.xml

internal fun MainActivity.showLogin() {
    currentSeller = null
    val view = showLayout(R.layout.screen_login, showBottomNavigation = false)
    view.findViewById<View>(R.id.open_register).setOnClickListener { showRegister() }
    view.findViewById<View>(R.id.login_continue).setOnClickListener {
        val email = view.findViewById<EditText>(R.id.login_email).text.toString().trim()
        val password = view.findViewById<EditText>(R.id.login_password).text.toString()

        if (email.isBlank() || password.length < 6) {
            Toast.makeText(this, "Enter an email and 6+ character password.", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }

        store.signInOrCreate(email, password) { success, error ->
            if (success) {
                enterShop()
            } else {
                Toast.makeText(this, error ?: "Login failed.", Toast.LENGTH_LONG).show()
            }
        }
    }
}

internal fun MainActivity.showRegister() {
    val view = showLayout(
        layoutRes = R.layout.screen_register,
        showBottomNavigation = false,
        title = "Register",
        onBack = ::showLogin
    )
    view.findViewById<View>(R.id.register_submit).setOnClickListener {
        val form = view.registrationForm()
        val validationError = form.validationError()
        if (validationError != null) {
            Toast.makeText(this, validationError, Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }

        store.registerBuyer(form) { success, error ->
            if (success) {
                Toast.makeText(this, "Account created.", Toast.LENGTH_SHORT).show()
                enterShop()
            } else {
                Toast.makeText(this, error ?: "Registration failed.", Toast.LENGTH_LONG).show()
            }
        }
    }
}
