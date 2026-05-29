package com.example.mobile_lazada_ph

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

// Screens: screen_checkout.xml, screen_order_confirmation.xml

internal fun MainActivity.showCheckout() {
    val view = showLayout(
        layoutRes = R.layout.screen_checkout,
        showBottomNavigation = false,
        title = "Checkout",
        onBack = ::openCartTab
    )
    val container = view.findViewById<LinearLayout>(R.id.checkout_container)
    val checkoutItems = selectedCartItems()
    val shippingFee = checkoutShippingFee(checkoutItems, checkoutShippingOption)
    val subtotal = checkoutItems.sumOf { it.product.priceValue * it.quantity }
    val discount = checkoutDiscount(subtotal, checkoutVoucherCode)
    val total = (subtotal + shippingFee - discount).coerceAtLeast(0)

    container.removeAllViews()
    cartStockWarnings(checkoutItems).forEach { warning ->
        container.addView(statusText(warning), cardParams())
    }
    container.addView(addressCheckoutCard(), cardParams())
    container.addView(paymentCheckoutCard(), cardParams())
    container.addView(voucherCheckoutCard(subtotal), cardParams())
    container.addView(shippingCheckoutCard(checkoutItems), cardParams())
    container.addView(sectionCard("Delivery", listOf(
        "Shipping" to shippingFee.toPesoText(),
        "ETA" to checkoutDeliveryEta()
    )), cardParams())
    container.addView(sectionCard("Items", checkoutItems.map {
        "${it.quantity}x ${it.product.title}" to (it.product.priceValue * it.quantity).toPesoText()
    } + listOf(
        "Subtotal" to subtotal.toPesoText(),
        "Voucher" to "-${discount.toPesoText()}",
        "Shipping Fee" to shippingFee.toPesoText(),
        "Total" to total.toPesoText()
    )), cardParams())

    view.findViewById<TextView>(R.id.checkout_total).text = "Total\n${total.toPesoText()}"
    view.findViewById<View>(R.id.place_order_button).setOnClickListener {
        if (checkoutItems.isEmpty()) {
            container.addView(statusText("Select at least one cart item before placing an order."), 0, cardParams())
            return@setOnClickListener
        }
        store.checkout(
            items = checkoutItems,
            shippingAddress = store.address,
            paymentMethod = checkoutPaymentMethod,
            shippingFee = shippingFee,
            voucherCode = checkoutVoucherCode,
            discount = discount,
            deliveryEta = checkoutDeliveryEta()
        ) { success, result, error ->
            if (success && result != null) {
                removeCheckedOutCartItems(checkoutItems)
                showOrderConfirmation(result)
            } else {
                Toast.makeText(this, error ?: "Checkout failed.", Toast.LENGTH_LONG).show()
            }
        }
    }
}

internal fun MainActivity.showOrderConfirmation(result: CheckoutResult) {
    val view = showLayout(
        layoutRes = R.layout.screen_order_confirmation,
        showBottomNavigation = false,
        title = "Order Placed",
        onBack = ::showBuyerOrders
    )
    val container = view.findViewById<LinearLayout>(R.id.order_confirmation_container)
    container.removeAllViews()
    container.addView(sectionCard("Order Confirmed", listOf(
        "Order ID" to result.orderId,
        "Total" to result.total.toPesoText(),
        "Payment" to "${result.paymentMethod.paymentMethodLabel()} - ${result.paymentStatus.paymentStatusLabel()}",
        "Next Step" to "Seller will accept, pack, and ship your order."
    )), cardParams())
    container.addView(trackingCard("pending_seller_acceptance"), cardParams())
    view.findViewById<View>(R.id.confirmation_continue_shopping).setOnClickListener {
        bottomNav.visibility = View.VISIBLE
        bottomNav.selectedItemId = R.id.nav_home
        showHome()
    }
    view.findViewById<View>(R.id.confirmation_view_orders).setOnClickListener { showBuyerOrders() }
}

internal fun MainActivity.addressCheckoutCard(): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    card.addView(orderHeader("Shipping Address", "Edit").apply {
        setOnClickListener { showAddressEdit() }
    })
    card.addView(orderDetail(store.address.addressBookText()))
    return card
}

internal fun MainActivity.paymentCheckoutCard(): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    card.addView(TextView(this).apply {
        text = "Payment Method"
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 19f
        typeface = Typeface.DEFAULT_BOLD
    })
    listOf("cash_on_delivery", "wallet", "card", "gcash", "maya").forEach { method ->
        card.addView(paymentOptionButton(method), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
            setMargins(0, dp(10), 0, 0)
        })
    }
    return card
}

internal fun MainActivity.paymentOptionButton(method: String): Button {
    val selected = checkoutPaymentMethod == method
    return Button(this).apply {
        text = if (selected) "${method.paymentMethodLabel()}  Selected" else method.paymentMethodLabel()
        textSize = 15f
        isAllCaps = false
        setTextColor(if (selected) Color.WHITE else Color.rgb(45, 71, 120))
        background = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(if (selected) Color.rgb(232, 79, 136) else Color.WHITE)
            setStroke(dp(1), if (selected) Color.rgb(232, 79, 136) else Color.rgb(45, 71, 120))
        }
        setOnClickListener {
            checkoutPaymentMethod = method
            showCheckout()
        }
    }
}

internal fun MainActivity.voucherCheckoutCard(subtotal: Long): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    card.addView(TextView(this).apply {
        text = "Voucher"
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 19f
        typeface = Typeface.DEFAULT_BOLD
    })
    listOf("", "SAVE50", "LAZADA10").forEach { code ->
        val label = if (code.isBlank()) "No voucher" else "$code  -${checkoutDiscount(subtotal, code).toPesoText()}"
        card.addView(optionButton(label, checkoutVoucherCode == code) {
            checkoutVoucherCode = code
            showCheckout()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply {
            setMargins(0, dp(10), 0, 0)
        })
    }
    return card
}

internal fun MainActivity.shippingCheckoutCard(items: List<CartItem>): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    card.addView(TextView(this).apply {
        text = "Shipping Option"
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 19f
        typeface = Typeface.DEFAULT_BOLD
    })
    listOf("standard" to "Standard Delivery", "express" to "Express Delivery").forEach { (option, label) ->
        card.addView(optionButton("$label  ${checkoutShippingFee(items, option).toPesoText()}", checkoutShippingOption == option) {
            checkoutShippingOption = option
            showCheckout()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply {
            setMargins(0, dp(10), 0, 0)
        })
    }
    return card
}

internal fun MainActivity.optionButton(label: String, selected: Boolean, onClick: () -> Unit): Button {
    return Button(this).apply {
        text = if (selected) "$label  Selected" else label
        textSize = 15f
        isAllCaps = false
        setTextColor(if (selected) Color.WHITE else Color.rgb(45, 71, 120))
        background = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(if (selected) Color.rgb(232, 79, 136) else Color.WHITE)
            setStroke(dp(1), if (selected) Color.rgb(232, 79, 136) else Color.rgb(45, 71, 120))
        }
        setOnClickListener { onClick() }
    }
}

internal fun MainActivity.checkoutShippingFee(items: List<CartItem>, option: String = checkoutShippingOption): Long {
    if (items.isEmpty()) return 0
    val subtotal = items.sumOf { it.product.priceValue * it.quantity }
    if (option == "express") return 99
    return if (subtotal >= 1000) 0 else 49
}

internal fun MainActivity.checkoutDiscount(subtotal: Long, code: String): Long {
    return when (code) {
        "SAVE50" -> if (subtotal >= 500) 50 else 0
        "LAZADA10" -> (subtotal / 10).coerceAtMost(150)
        else -> 0
    }
}

internal fun MainActivity.checkoutDeliveryEta(): String {
    return if (checkoutShippingOption == "express") "1-2 days after seller accepts" else "2-5 days after seller accepts"
}

internal fun MainActivity.cartStockWarnings(items: List<CartItem> = selectedCartItems()): List<String> {
    return items.mapNotNull { item ->
        val stock = item.product.stock
        when {
            stock <= 0 -> "${item.product.title}: stock will be verified before checkout."
            item.quantity > stock -> "${item.product.title}: only $stock left in stock."
            stock <= 5 -> "${item.product.title}: low stock, $stock left."
            else -> null
        }
    }
}
