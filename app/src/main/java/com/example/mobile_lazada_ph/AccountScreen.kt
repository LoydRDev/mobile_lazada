package com.example.mobile_lazada_ph

import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast

// Screens: screen_account.xml, screen_settings.xml, screen_account_info.xml, screen_payment_settings.xml

internal fun MainActivity.showAccount() {
    val view = showLayout(R.layout.screen_account)
    view.findViewById<TextView>(R.id.account_name).text = store.profile.fullName
    view.findViewById<View>(R.id.account_settings).setOnClickListener { showSettings() }
    view.findViewById<View>(R.id.account_my_orders).setOnClickListener { showBuyerOrders() }
    view.findViewById<View>(R.id.order_tab_to_pay).setOnClickListener { showToPayOrders() }
    view.findViewById<View>(R.id.order_tab_to_ship).setOnClickListener { showToShipOrders() }
    view.findViewById<View>(R.id.order_tab_to_receive).setOnClickListener { showToReceiveOrders() }
    view.findViewById<View>(R.id.order_tab_returns).setOnClickListener { showReturnOrders() }
    view.findViewById<View>(R.id.account_seller_center).setOnClickListener { openSellerCenter() }
    renderProducts(view)
}

internal fun MainActivity.showSettings() {
    val view = showLayout(
        layoutRes = R.layout.screen_settings,
        showBottomNavigation = false,
        title = "Settings",
        onBack = ::returnToAccount
    )
    view.findViewById<View>(R.id.settings_account_info).setOnClickListener { showAccountInfo() }
    view.findViewById<View>(R.id.settings_payment).setOnClickListener { showPaymentSettings() }
    view.findViewById<View>(R.id.settings_address).setOnClickListener { showAddressBook() }
    view.findViewById<View>(R.id.logout).setOnClickListener { showLogin() }
}

internal fun MainActivity.showAccountInfo() {
    val view = showLayout(
        layoutRes = R.layout.screen_account_info,
        showBottomNavigation = false,
        title = "Account Information",
        onBack = ::showSettings
    )

    val nameInput = view.findViewById<EditText>(R.id.account_info_name)
    val phoneInput = view.findViewById<EditText>(R.id.account_info_phone)
    val emailInput = view.findViewById<EditText>(R.id.account_info_email)

    nameInput.setText(store.profile.fullName)
    phoneInput.setText(store.profile.phone)
    emailInput.setText(store.profile.email)
    view.findViewById<TextView>(R.id.account_info_lazada_id).text = "Lazada ID: ${store.profile.lazadaId}"

    view.findViewById<View>(R.id.account_info_save).setOnClickListener {
        val fullName = nameInput.text.toString().trim()
        val phone = phoneInput.text.toString().trim()
        val email = emailInput.text.toString().trim()

        when {
            fullName.length < 2 -> {
                Toast.makeText(this, "Enter your full name.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            phone.length < 10 -> {
                Toast.makeText(this, "Enter a valid phone number.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            email.isNotBlank() && (!email.contains("@") || !email.contains(".")) -> {
                Toast.makeText(this, "Enter a valid email address.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
        }

        store.updateCustomerProfile(fullName, phone, email) { success, error ->
            if (success) {
                Toast.makeText(this, "Account information saved.", Toast.LENGTH_SHORT).show()
                showSettings()
            } else {
                Toast.makeText(this, error ?: "Could not save account information.", Toast.LENGTH_LONG).show()
            }
        }
    }
}

internal fun MainActivity.showPaymentSettings() {
    showLayout(
        layoutRes = R.layout.screen_payment_settings,
        showBottomNavigation = false,
        title = "Payment Settings",
        onBack = ::showSettings
    )
}
