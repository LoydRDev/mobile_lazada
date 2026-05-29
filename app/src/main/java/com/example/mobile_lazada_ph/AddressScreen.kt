package com.example.mobile_lazada_ph

import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast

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
    view.findViewById<EditText>(R.id.address_recipient).setText(store.address.recipient)
    view.findViewById<EditText>(R.id.address_phone).setText(store.address.phone)
    view.findViewById<EditText>(R.id.address_line).setText(store.address.line)
    view.findViewById<EditText>(R.id.address_city).setText(store.address.city)
    view.findViewById<EditText>(R.id.address_category).setText(store.address.category)
    view.findViewById<View>(R.id.address_save).setOnClickListener {
        val nextAddress = DeliveryAddress(
            recipient = view.findViewById<EditText>(R.id.address_recipient).text.toString().trim(),
            phone = view.findViewById<EditText>(R.id.address_phone).text.toString().trim(),
            line = view.findViewById<EditText>(R.id.address_line).text.toString().trim(),
            city = view.findViewById<EditText>(R.id.address_city).text.toString().trim(),
            category = view.findViewById<EditText>(R.id.address_category).text.toString().trim().ifBlank { "HOME" }
        )
        if (nextAddress.recipient.length < 2 || nextAddress.phone.length < 8 ||
            nextAddress.line.length < 6 || nextAddress.city.length < 2
        ) {
            Toast.makeText(this, "Complete recipient, phone, street, and city.", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }
        store.saveAddress(nextAddress)
        Toast.makeText(this, "Address saved", Toast.LENGTH_SHORT).show()
        showAddressBook()
    }
}
