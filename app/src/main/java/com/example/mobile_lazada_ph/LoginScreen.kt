package com.example.mobile_lazada_ph

import android.view.View
import android.widget.EditText
import android.widget.Toast

// Screens: screen_login.xml, screen_register.xml

internal fun MainActivity.showLogin() {
    currentSeller = null
    sellerCenterDirectMode = false
    val view = showLayout(R.layout.screen_login, showBottomNavigation = false)
    view.findViewById<View>(R.id.open_register).setOnClickListener { showRegister() }
    view.findViewById<View>(R.id.open_seller_login).setOnClickListener { showSellerLogin() }
    view.findViewById<View>(R.id.login_continue).setOnClickListener {
        val emailInput = view.findViewById<EditText>(R.id.login_email)
        val passwordInput = view.findViewById<EditText>(R.id.login_password)
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()

        emailInput.clearValidationError()
        passwordInput.clearValidationError()
        if (!emailInput.requireEmail("Enter a valid email address.")) {
            return@setOnClickListener
        }
        if (!passwordInput.requireMinimumLength("Password must be at least 6 characters.", 6)) {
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

internal fun MainActivity.showSellerLogin(returnToBuyerAccount: Boolean = false) {
    currentSeller = null
    val view = showLayout(
        layoutRes = R.layout.screen_seller_login,
        showBottomNavigation = false,
        title = "Seller Login",
        onBack = if (returnToBuyerAccount) ::returnToAccount else ::showLogin
    )
    view.findViewById<View>(R.id.open_seller_register).setOnClickListener {
        showSellerRegister(returnToBuyerAccount = returnToBuyerAccount)
    }
    view.findViewById<View>(R.id.seller_login_submit).setOnClickListener {
        val emailInput = view.findViewById<EditText>(R.id.seller_login_email)
        val passwordInput = view.findViewById<EditText>(R.id.seller_login_password)

        emailInput.clearValidationError()
        passwordInput.clearValidationError()
        if (!emailInput.requireEmail("Enter a valid seller email address.")) return@setOnClickListener
        if (!passwordInput.requireMinimumLength("Password must be at least 6 characters.", 6)) return@setOnClickListener

        showLoading("Opening Seller Center...")
        store.signInOrCreate(emailInput.text.toString().trim(), passwordInput.text.toString()) { success, error ->
            if (!success) {
                Toast.makeText(this, error ?: "Seller login failed.", Toast.LENGTH_LONG).show()
                showSellerLogin(returnToBuyerAccount = returnToBuyerAccount)
                return@signInOrCreate
            }
            store.loadSellerProfile { seller, sellerError ->
                if (seller != null) {
                    currentSeller = seller
                    sellerCenterDirectMode = !returnToBuyerAccount
                    showSellerOrders()
                } else {
                    Toast.makeText(this, sellerError ?: "No seller shop is linked to this login.", Toast.LENGTH_LONG).show()
                    showSellerLogin(returnToBuyerAccount = returnToBuyerAccount)
                }
            }
        }
    }
}

internal fun MainActivity.showSellerRegister(returnToBuyerAccount: Boolean = false) {
    val view = showLayout(
        layoutRes = R.layout.screen_seller_register,
        showBottomNavigation = false,
        title = "Create Seller",
        onBack = { showSellerLogin(returnToBuyerAccount = returnToBuyerAccount) }
    )
    view.findViewById<View>(R.id.seller_register_submit).setOnClickListener {
        val nameInput = view.findViewById<EditText>(R.id.seller_account_name)
        val emailInput = view.findViewById<EditText>(R.id.seller_account_email)
        val ownerPhoneInput = view.findViewById<EditText>(R.id.seller_account_phone)
        val passwordInput = view.findViewById<EditText>(R.id.seller_account_password)
        val confirmPasswordInput = view.findViewById<EditText>(R.id.seller_account_confirm_password)
        val shopInput = view.findViewById<EditText>(R.id.seller_register_shop_name)
        val pickupInput = view.findViewById<EditText>(R.id.seller_register_pickup_address)
        val sellerPhoneInput = view.findViewById<EditText>(R.id.seller_register_phone)

        listOf(
            nameInput,
            emailInput,
            ownerPhoneInput,
            passwordInput,
            confirmPasswordInput,
            shopInput,
            pickupInput,
            sellerPhoneInput
        ).forEach { it.clearValidationError() }

        if (!nameInput.requireMinimumLength("Enter the owner full name.", 2)) return@setOnClickListener
        if (!emailInput.requireEmail("Enter a valid seller email address.")) return@setOnClickListener
        if (!ownerPhoneInput.requirePhone("Enter a valid owner phone number.")) return@setOnClickListener
        if (!passwordInput.requireMinimumLength("Password must be at least 6 characters.", 6)) return@setOnClickListener
        if (passwordInput.text.toString() != confirmPasswordInput.text.toString()) {
            confirmPasswordInput.error = "Passwords do not match."
            confirmPasswordInput.requestFocus()
            return@setOnClickListener
        }
        if (!shopInput.requireMinimumLength("Enter your shop name.", 2)) return@setOnClickListener
        if (!pickupInput.requireMinimumLength("Enter a complete pickup address.", 6)) return@setOnClickListener
        if (!sellerPhoneInput.requirePhone("Enter a valid seller phone number.", minLength = 8)) return@setOnClickListener

        val accountForm = RegistrationForm(
            fullName = nameInput.text.toString().trim(),
            email = emailInput.text.toString().trim(),
            phone = ownerPhoneInput.text.toString().trim(),
            password = passwordInput.text.toString(),
            confirmPassword = confirmPasswordInput.text.toString()
        )

        showLoading("Creating Seller Center...")
        store.registerSellerAccount(
            accountForm = accountForm,
            shopName = shopInput.text.toString().trim(),
            pickupAddress = pickupInput.text.toString().trim(),
            sellerPhone = sellerPhoneInput.text.toString().trim()
        ) { success, seller, error ->
            if (success && seller != null) {
                currentSeller = seller
                sellerCenterDirectMode = !returnToBuyerAccount
                Toast.makeText(this, "Seller shop created.", Toast.LENGTH_SHORT).show()
                showSellerOrders()
            } else {
                Toast.makeText(this, error ?: "Seller registration failed.", Toast.LENGTH_LONG).show()
                showSellerRegister(returnToBuyerAccount = returnToBuyerAccount)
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
        if (!view.validateRegistrationForm()) {
            return@setOnClickListener
        }
        val form = view.registrationForm()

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
