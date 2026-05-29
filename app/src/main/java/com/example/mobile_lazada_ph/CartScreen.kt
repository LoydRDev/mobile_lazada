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

// Screens: screen_cart.xml

internal fun MainActivity.showCart() {
    val view = showLayout(R.layout.screen_cart)
    loadPersistedCart(view)
    view.findViewById<View>(R.id.checkout_button).setOnClickListener {
        if (cartItems.isEmpty()) {
            Toast.makeText(this, "Tap a product first to add it to cart.", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }
        showCheckout()
    }
}

internal fun MainActivity.openCartTab() {
    bottomNav.visibility = View.VISIBLE
    if (bottomNav.selectedItemId == R.id.nav_cart) {
        showCart()
    } else {
        bottomNav.selectedItemId = R.id.nav_cart
    }
}

internal fun MainActivity.loadPersistedCart(view: View) {
    val container = view.findViewById<LinearLayout?>(R.id.cart_items_container)
    container?.removeAllViews()
    container?.addView(statusText("Loading cart..."))
    store.loadCart { items ->
        cartItems.clear()
        cartItems.addAll(items)
        bindCartSummary(view)
        container?.removeAllViews()
        if (items.isEmpty()) {
            container?.addView(statusText("Your cart is empty. Tap products on Home or LazMall to add them."))
        } else {
            items.forEach { item ->
                container?.addView(cartRow(item), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)).apply {
                    setMargins(0, 0, 0, dp(12))
                })
            }
        }
    }
}

internal fun MainActivity.bindCartSummary(view: View) {
    val total = cartItems.sumOf { it.product.priceValue * it.quantity }
    val count = cartItems.sumOf { it.quantity }
    view.findViewById<TextView?>(R.id.cart_summary)?.text = "Subtotal: ${total.toPesoText()}\nShipping Fee: P0"
    view.findViewById<TextView?>(R.id.checkout_button)?.text = "Check Out ($count)"
}

internal fun MainActivity.cartRow(item: CartItem): View {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = cardBackground()
        elevation = dp(1).toFloat()
        setPadding(0, 0, dp(10), 0)
    }
    row.addView(productImage(item.product), LinearLayout.LayoutParams(dp(118), ViewGroup.LayoutParams.MATCH_PARENT))

    val details = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), 0, 0, 0)
    }
    details.addView(TextView(this).apply {
        text = item.product.title
        setTextColor(Color.rgb(45, 71, 120))
        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 2
    })
    details.addView(TextView(this).apply {
        text = "${item.product.price}  Subtotal: ${(item.product.priceValue * item.quantity).toPesoText()}"
        setTextColor(Color.rgb(232, 79, 136))
        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(4), 0, 0)
    })
    details.addView(cartControls(item), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(52)))
    row.addView(details, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
    return row
}

internal fun MainActivity.cartControls(item: CartItem): View {
    return LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL

        addView(smallButton("-") { changeCartQuantity(item, item.quantity - 1) })
        addView(TextView(this@cartControls).apply {
            text = "  ${item.quantity}  "
            setTextColor(Color.rgb(26, 28, 36))
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
        })
        addView(smallButton("+") { changeCartQuantity(item, item.quantity + 1) })
        addView(smallButton("Remove") {
            removeCartItem(item)
        }, LinearLayout.LayoutParams(dp(96), dp(42)).apply {
            setMargins(dp(12), 0, 0, 0)
        })
    }
}

internal fun MainActivity.smallButton(label: String, onClick: () -> Unit): Button {
    return Button(this).apply {
        text = label
        textSize = 14f
        isAllCaps = false
        setTextColor(Color.rgb(232, 79, 136))
        background = GradientDrawable().apply {
            setColor(Color.rgb(255, 250, 252))
            cornerRadius = dp(8).toFloat()
            setStroke(dp(1), Color.rgb(241, 231, 236))
        }
        setOnClickListener { onClick() }
    }
}

internal fun MainActivity.changeCartQuantity(item: CartItem, quantity: Long) {
    store.updateCartQuantity(item.product.documentId, quantity) { success, error ->
        if (success) {
            reloadCurrentCart()
        } else {
            Toast.makeText(this, error ?: "Quantity update failed.", Toast.LENGTH_LONG).show()
        }
    }
}

internal fun MainActivity.removeCartItem(item: CartItem) {
    store.removeFromCart(item.product.documentId) { success, error ->
        if (success) {
            reloadCurrentCart()
        } else {
            Toast.makeText(this, error ?: "Remove failed.", Toast.LENGTH_LONG).show()
        }
    }
}

internal fun MainActivity.reloadCurrentCart() {
    if (bottomNav.selectedItemId == R.id.nav_cart) {
        showCart()
    } else {
        store.loadCart { items ->
            cartItems.clear()
            cartItems.addAll(items)
        }
    }
}
