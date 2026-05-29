package com.example.mobile_lazada_ph

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

// Screens: screen_cart.xml

internal fun MainActivity.showCart() {
    val view = showLayout(R.layout.screen_cart)
    view.findViewById<CheckBox>(R.id.cart_select_all).isEnabled = false
    view.findViewById<View>(R.id.checkout_button).setOnClickListener {
        if (cartItems.isNotEmpty() && selectedCartItems().isNotEmpty()) showCheckout()
    }
    loadPersistedCart(view)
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

        val loadedKeys = items.map { it.cartSelectionKey() }.toSet()
        selectedCartProductIds.retainAll(loadedKeys)
        if (items.isNotEmpty() && selectedCartProductIds.isEmpty()) {
            selectedCartProductIds.addAll(loadedKeys)
        }

        renderCartItems(view, items)
    }
}

internal fun MainActivity.renderCartItems(view: View, items: List<CartItem>) {
    val container = view.findViewById<LinearLayout?>(R.id.cart_items_container)
    bindCartSummary(view)
    bindSelectAll(view, items)

    container?.removeAllViews()
    if (items.isEmpty()) {
        container?.addView(statusText("Your cart is empty. Tap products on Home or LazMall to add them."))
        return
    }

    items.forEach { item ->
        container?.addView(cartRow(item, view), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)).apply {
            setMargins(0, 0, 0, dp(12))
        })
    }
}

internal fun MainActivity.bindSelectAll(view: View, items: List<CartItem>) {
    val selectAll = view.findViewById<CheckBox>(R.id.cart_select_all)
    val loadedKeys = items.map { it.cartSelectionKey() }
    val allSelected = items.isNotEmpty() && selectedCartProductIds.containsAll(loadedKeys)

    selectAll.setOnCheckedChangeListener(null)
    selectAll.isChecked = allSelected
    selectAll.isEnabled = items.isNotEmpty()
    selectAll.alpha = if (items.isEmpty()) 0.55f else 1f
    selectAll.setOnCheckedChangeListener { _, checked ->
        selectedCartProductIds.clear()
        if (checked) {
            selectedCartProductIds.addAll(cartItems.map { it.cartSelectionKey() })
        }
        renderCartItems(view, cartItems)
    }
}

internal fun CartItem.cartSelectionKey(): String {
    return product.documentId.ifBlank { product.title }
}

internal fun MainActivity.selectedCartItems(): List<CartItem> {
    return cartItems.filter { selectedCartProductIds.contains(it.cartSelectionKey()) }
}

internal fun MainActivity.removeCheckedOutCartItems(items: List<CartItem>) {
    val checkedOutKeys = items.map { it.cartSelectionKey() }.toSet()
    if (checkedOutKeys.containsAll(cartItems.map { it.cartSelectionKey() })) {
        cartItems.clear()
        selectedCartProductIds.clear()
        store.clearCart()
        return
    }

    cartItems.removeAll { checkedOutKeys.contains(it.cartSelectionKey()) }
    selectedCartProductIds.removeAll(checkedOutKeys)
    items.forEach { item ->
        item.product.documentId.takeIf { it.isNotBlank() }?.let { productId ->
            store.removeFromCart(productId) { _, _ -> }
        }
    }
}

internal fun MainActivity.bindCartSummary(view: View) {
    val selectedItems = selectedCartItems()
    val total = selectedItems.sumOf { it.product.priceValue * it.quantity }
    val count = selectedItems.sumOf { it.quantity }
    view.findViewById<TextView?>(R.id.cart_summary)?.text = "Subtotal: ${total.toPesoText()}\nShipping Fee: P0"
    view.findViewById<TextView?>(R.id.checkout_button)?.apply {
        text = "Check Out ($count)"
        isEnabled = cartItems.isNotEmpty() && selectedItems.isNotEmpty()
        alpha = if (isEnabled) 1f else 0.45f
    }
}

internal fun MainActivity.cartRow(item: CartItem, root: View): View {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = cardBackground()
        elevation = dp(1).toFloat()
        setPadding(dp(2), 0, dp(10), 0)
    }
    row.addView(cartItemCheckbox(item, root), LinearLayout.LayoutParams(dp(42), ViewGroup.LayoutParams.MATCH_PARENT))
    row.addView(productImage(item.product), LinearLayout.LayoutParams(dp(104), ViewGroup.LayoutParams.MATCH_PARENT))

    val details = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(10), 0, 0, 0)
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

internal fun MainActivity.cartItemCheckbox(item: CartItem, root: View): CheckBox {
    return CheckBox(this).apply {
        buttonTintList = ColorStateList.valueOf(Color.rgb(232, 79, 136))
        isChecked = selectedCartProductIds.contains(item.cartSelectionKey())
        gravity = android.view.Gravity.CENTER
        setOnCheckedChangeListener { _, checked ->
            if (checked) {
                selectedCartProductIds.add(item.cartSelectionKey())
            } else {
                selectedCartProductIds.remove(item.cartSelectionKey())
            }
            renderCartItems(root, cartItems)
        }
    }
}

internal fun MainActivity.cartControls(item: CartItem): View {
    return LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL

        addView(smallButton("-") { changeCartQuantity(item, item.quantity - 1) }, quantityButtonParams())
        addView(TextView(this@cartControls).apply {
            text = item.quantity.toString()
            gravity = android.view.Gravity.CENTER
            setTextColor(Color.rgb(26, 28, 36))
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(dp(42), dp(38)))
        addView(smallButton("+") { changeCartQuantity(item, item.quantity + 1) }, quantityButtonParams())
        addView(smallButton("Remove") {
            removeCartItem(item)
        }, LinearLayout.LayoutParams(dp(96), dp(42)).apply {
            setMargins(dp(12), 0, 0, 0)
        })
    }
}

internal fun MainActivity.quantityButtonParams(): LinearLayout.LayoutParams {
    return LinearLayout.LayoutParams(dp(38), dp(38))
}

internal fun MainActivity.smallButton(label: String, onClick: () -> Unit): Button {
    val isQuantityButton = label == "-" || label == "+"
    return Button(this).apply {
        text = label
        textSize = if (isQuantityButton) 20f else 14f
        isAllCaps = false
        gravity = android.view.Gravity.CENTER
        includeFontPadding = false
        minWidth = 0
        minHeight = 0
        minimumWidth = 0
        minimumHeight = 0
        setPadding(0, 0, 0, dp(1))
        setTextColor(if (isQuantityButton) Color.rgb(45, 71, 120) else Color.rgb(232, 79, 136))
        typeface = Typeface.DEFAULT_BOLD
        background = GradientDrawable().apply {
            setColor(if (isQuantityButton) Color.rgb(243, 247, 255) else Color.rgb(255, 250, 252))
            cornerRadius = dp(if (isQuantityButton) 10 else 8).toFloat()
            setStroke(dp(1), if (isQuantityButton) Color.rgb(45, 71, 120) else Color.rgb(241, 231, 236))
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
            selectedCartProductIds.remove(item.cartSelectionKey())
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
            selectedCartProductIds.retainAll(items.map { it.cartSelectionKey() }.toSet())
        }
    }
}
