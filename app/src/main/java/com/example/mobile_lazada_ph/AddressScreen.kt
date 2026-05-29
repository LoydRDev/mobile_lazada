package com.example.mobile_lazada_ph

import android.view.View
import android.widget.EditText
import android.widget.TextView

// Screens: screen_address_book.xml, screen_address_edit.xml

internal fun MainActivity.showAddressBook() {
    val view = showLayout(
        layoutRes = R.layout.screen_address_book,
        showBottomNavigation = false,
        title = "My Address",
        onBack = ::showSettings
    )
    view.findViewById<TextView?>(R.id.address_book_current)?.text = store.address.addressBookText()
    view.findViewById<View>(R.id.address_add).setOnClickListener { showAddressEdit() }
    view.findViewById<View>(R.id.address_edit).setOnClickListener { showAddressEdit() }
}

internal fun MainActivity.showAddressEdit() {
    val view = showLayout(
        layoutRes = R.layout.screen_address_edit,
        showBottomNavigation = false,
        title = "Add New Address",
        onBack = ::showAddressBook
    )
    val recipientInput = view.findViewById<EditText>(R.id.address_recipient)
    val phoneInput = view.findViewById<EditText>(R.id.address_phone)
    val lineInput = view.findViewById<EditText>(R.id.address_line)
    val cityInput = view.findViewById<EditText>(R.id.address_city)
    val categoryInput = view.findViewById<EditText>(R.id.address_category)

    recipientInput.setText(store.address.recipient)
    phoneInput.setText(store.address.phone)
    lineInput.setText(store.address.line)
    cityInput.setText(store.address.city)
    categoryInput.setText(store.address.category)
    view.findViewById<View>(R.id.address_save).setOnClickListener {
        listOf(recipientInput, phoneInput, lineInput, cityInput, categoryInput).forEach { it.clearValidationError() }
        if (!recipientInput.requireMinimumLength("Enter the recipient name.", 2)) return@setOnClickListener
        if (!phoneInput.requirePhone("Enter a valid phone number.", minLength = 8)) return@setOnClickListener
        if (!lineInput.requireMinimumLength("Enter the street, house, or building details.", 6)) return@setOnClickListener
        if (!cityInput.requireMinimumLength("Enter the city or barangay.", 2)) return@setOnClickListener

        val nextAddress = DeliveryAddress(
            recipient = recipientInput.text.toString().trim(),
            phone = phoneInput.text.toString().trim(),
            line = lineInput.text.toString().trim(),
            city = cityInput.text.toString().trim(),
            category = categoryInput.text.toString().trim().ifBlank { "HOME" }
        )
        store.saveAddress(nextAddress)
        showAddressBook()
    }
}
