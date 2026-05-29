package com.example.mobile_lazada_ph

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog

// Screens: screen_seller_onboarding.xml, screen_seller_orders.xml,
//          screen_seller_products.xml, screen_order_detail.xml (seller side)

internal fun MainActivity.openSellerCenter() {
    sellerCenterDirectMode = false
    store.loadSellerProfile { seller, error ->
        when {
            seller != null -> {
                currentSeller = seller
                showSellerOrders()
            }
            error != null -> Toast.makeText(this, error, Toast.LENGTH_LONG).show()
            else -> showSellerOnboarding()
        }
    }
}

internal fun MainActivity.showSellerOnboarding() {
    val view = showLayout(
        layoutRes = R.layout.screen_seller_onboarding,
        showBottomNavigation = false,
        title = "Become a Seller",
        onBack = ::returnToAccount
    )
    view.findViewById<View>(R.id.seller_register_submit).setOnClickListener {
        val shopInput = view.findViewById<EditText>(R.id.seller_shop_name)
        val pickupInput = view.findViewById<EditText>(R.id.seller_pickup_address)
        val phoneInput = view.findViewById<EditText>(R.id.seller_phone)
        listOf(shopInput, pickupInput, phoneInput).forEach { it.clearValidationError() }
        if (!shopInput.requireMinimumLength("Enter your shop name.", 2)) return@setOnClickListener
        if (!pickupInput.requireMinimumLength("Enter a complete pickup address.", 6)) return@setOnClickListener
        if (!phoneInput.requirePhone("Enter a valid seller phone number.", minLength = 8)) return@setOnClickListener

        val shopName = shopInput.text.toString().trim()
        val pickupAddress = pickupInput.text.toString().trim()
        val phone = phoneInput.text.toString().trim()
        store.registerSeller(shopName, pickupAddress, phone) { success, seller, error ->
            if (success && seller != null) {
                currentSeller = seller
                Toast.makeText(this, "Seller shop created.", Toast.LENGTH_SHORT).show()
                showSellerOrders()
            } else {
                Toast.makeText(this, error ?: "Seller registration failed.", Toast.LENGTH_LONG).show()
            }
        }
    }
}

internal fun MainActivity.showSellerProfileEdit() {
    val seller = currentSeller
    if (seller == null) {
        openSellerCenter()
        return
    }

    val view = showLayout(
        layoutRes = R.layout.screen_seller_onboarding,
        showBottomNavigation = false,
        title = "Edit Shop Info",
        onBack = ::showSellerOrders
    )
    val shopInput = view.findViewById<EditText>(R.id.seller_shop_name)
    val pickupInput = view.findViewById<EditText>(R.id.seller_pickup_address)
    val phoneInput = view.findViewById<EditText>(R.id.seller_phone)
    val submitButton = view.findViewById<Button>(R.id.seller_register_submit)

    shopInput.setText(seller.shopName)
    pickupInput.setText(seller.pickupAddress)
    phoneInput.setText(seller.phone)
    submitButton.text = "Save Shop Info"

    submitButton.setOnClickListener {
        listOf(shopInput, pickupInput, phoneInput).forEach { it.clearValidationError() }
        if (!shopInput.requireMinimumLength("Enter your shop name.", 2)) return@setOnClickListener
        if (!pickupInput.requireMinimumLength("Enter a complete pickup address.", 6)) return@setOnClickListener
        if (!phoneInput.requirePhone("Enter a valid seller phone number.", minLength = 8)) return@setOnClickListener

        store.updateSellerProfile(
            seller = seller,
            shopName = shopInput.text.toString().trim(),
            pickupAddress = pickupInput.text.toString().trim(),
            phone = phoneInput.text.toString().trim()
        ) { success, updatedSeller, error ->
            if (success && updatedSeller != null) {
                currentSeller = updatedSeller
                Toast.makeText(this, "Shop information updated.", Toast.LENGTH_SHORT).show()
                showSellerOrders()
            } else {
                Toast.makeText(this, error ?: "Shop update failed.", Toast.LENGTH_LONG).show()
            }
        }
    }
}

internal fun MainActivity.showSellerOrders() {
    val seller = currentSeller
    if (seller == null) {
        openSellerCenter()
        return
    }
    val view = showLayout(
        layoutRes = R.layout.screen_seller_orders,
        showBottomNavigation = false,
        title = "Seller Center",
        onBack = if (sellerCenterDirectMode) ::showLogin else ::returnToAccount
    )
    view.findViewById<View>(R.id.seller_products_button).setOnClickListener { showSellerProducts() }
    val ordersContainer = view.findViewById<LinearLayout>(R.id.seller_orders_container)
    ordersContainer.removeAllViews()
    ordersContainer.addView(sellerCenterHero(seller), cardParams())
    ordersContainer.addView(statusText("Loading incoming orders..."))

    activeStoreListeners.add(store.listenSellerOrders(seller.sellerId) { orders, error ->
        ordersContainer.removeAllViews()
        ordersContainer.addView(sellerCenterHero(seller), cardParams())
        ordersContainer.addView(sellerOrderSummaryCard(orders), cardParams())
        ordersContainer.addView(sellerChecklistCard(), cardParams())
        when {
            error != null -> ordersContainer.addView(statusText(error))
            orders.isEmpty() -> ordersContainer.addView(statusText("No incoming seller orders yet. New checkout orders will appear here."))
            else -> orders.forEach { order ->
                ordersContainer.addView(sellerOrderCard(order), cardParams())
            }
        }
    })
}

internal fun MainActivity.showSellerProducts() {
    val seller = currentSeller
    if (seller == null) {
        openSellerCenter()
        return
    }
    val view = showLayout(
        layoutRes = R.layout.screen_seller_products,
        showBottomNavigation = false,
        title = "Add Product",
        onBack = ::showSellerOrders
    )
    val productsContainer = view.findViewById<LinearLayout>(R.id.seller_products_container)
    productsContainer.removeAllViews()
    productsContainer.addView(addProductCard(seller), cardParams())
    productsContainer.addView(statusText("Loading products..."))

    store.loadSellerProducts(seller.sellerId) { products, error ->
        if (productsContainer.childCount > 1) {
            productsContainer.removeViews(1, productsContainer.childCount - 1)
        }
        when {
            error != null -> productsContainer.addView(statusText(error))
            products.isEmpty() -> productsContainer.addView(statusText("No products yet. Add your first listing above."))
            else -> products.forEach { product ->
                productsContainer.addView(sellerProductCard(product), cardParams())
            }
        }
    }
}

internal fun MainActivity.showSellerProductEdit(product: Product) {
    val view = showLayout(
        layoutRes = R.layout.screen_seller_products,
        showBottomNavigation = false,
        title = "Edit Product",
        onBack = ::showSellerProducts
    )
    val container = view.findViewById<LinearLayout>(R.id.seller_products_container)
    container.removeAllViews()
    container.addView(editProductCard(product), cardParams())
}

internal fun MainActivity.showSellerOrderDetail(order: SellerOrder) {
    val view = showLayout(
        layoutRes = R.layout.screen_order_detail,
        showBottomNavigation = false,
        title = "Seller Order",
        onBack = ::showSellerOrders
    )
    view.setBackgroundResource(R.drawable.bg_seller_shell)
    val detailContainer = view.findViewById<LinearLayout>(R.id.order_detail_container)
    val actions = view.findViewById<LinearLayout>(R.id.order_detail_actions)
    detailContainer.removeAllViews()
    actions.removeAllViews()

    detailContainer.addView(sectionCard("Order ${order.orderId}", listOf(
        "Status" to order.status.sellerStatusLabel(),
        "Payment" to "${order.paymentMethod.paymentMethodLabel()} - ${order.paymentStatus.paymentStatusLabel()}",
        "Payout" to order.payoutStatus.payoutStatusLabel(),
        "Cancellation" to order.cancellationStatus.workflowStatusLabel(),
        "Return/Refund" to order.returnStatus.workflowStatusLabel()
    )))
    detailContainer.addView(sellerFlowRouteCard(order.status), cardParams())
    detailContainer.addView(sectionCard("Customer", listOf(
        "Name" to order.customerName,
        "Phone" to order.customerPhone,
        "Address" to order.address.ifBlank { "No delivery address" }
    )), cardParams())
    detailContainer.addView(sectionCard("Items", order.items.map {
        "${it.quantity}x ${it.name}" to it.subtotal.toPesoText()
    } + ("Total" to order.subtotal.toPesoText())), cardParams())
    val historyContainer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    historyContainer.addView(statusText("Loading order history..."))
    detailContainer.addView(historyContainer, cardParams())
    activeStoreListeners.add(store.listenOrderEvents(order.orderId) { events, error ->
        historyContainer.removeAllViews()
        val sellerEvents = events.filter { it.sellerId.isBlank() || it.sellerId == order.sellerId }
        when {
            error != null -> historyContainer.addView(statusText(error))
            sellerEvents.isEmpty() -> historyContainer.addView(statusText("No order history yet."))
            else -> historyContainer.addView(orderHistoryCard(sellerEvents))
        }
    })

    if (order.status == "pending_acceptance") {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(actionButton("Reject", Color.rgb(132, 136, 148)) {
            updateSellerOrder(order, "rejected", returnToDetail = true)
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(0, 0, dp(8), 0) })
        row.addView(actionButton("Approve", Color.rgb(40, 119, 240)) {
            updateSellerOrder(order, "accepted", returnToDetail = true)
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(dp(8), 0, 0, 0) })
        actions.addView(row)
    } else {
        order.status.nextSellerAction()?.let { (label, nextStatus) ->
            actions.addView(actionButton(label, Color.rgb(40, 119, 240)) {
                updateSellerOrder(order, nextStatus, returnToDetail = true)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)))
        }
    }
    if (order.status !in listOf("delivered", "rejected", "cancelled", "refunded")) {
        actions.addView(actionButton("Cancel Order", Color.rgb(132, 136, 148)) {
            updateSellerOrder(order, "cancelled", returnToDetail = true)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply {
            setMargins(0, dp(10), 0, 0)
        })
    }
    if (order.returnStatus == "requested" || order.status == "return_requested") {
        actions.addView(actionButton("Approve Refund", Color.rgb(40, 119, 240)) {
            updateSellerOrder(order, "refunded", returnToDetail = true)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply {
            setMargins(0, dp(10), 0, 0)
        })
    }
}

internal fun MainActivity.sellerOrderCard(order: SellerOrder): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(14), dp(16), dp(14))
        setOnClickListener { showSellerOrderDetail(order) }
    }
    card.addView(orderHeader("Order ${order.orderId}", order.status.sellerStatusLabel()))
    card.addView(orderDetail("${order.customerName}  ${order.customerPhone}"))
    card.addView(orderDetail("${order.paymentMethod.paymentMethodLabel()} - ${order.paymentStatus.paymentStatusLabel()} | Payout: ${order.payoutStatus.payoutStatusLabel()}"))
    if (order.cancellationStatus != "none" || order.returnStatus != "none") {
        card.addView(orderDetail("Cancel: ${order.cancellationStatus.workflowStatusLabel()} | Return: ${order.returnStatus.workflowStatusLabel()}"))
    }
    if (order.address.isNotBlank()) {
        card.addView(orderDetail(order.address))
    }
    card.addView(orderDetail(order.items.orderLinesText()))
    card.addView(orderTotal("Items: ${order.itemCount}    Total: ${order.subtotal.toPesoText()}"))

    if (order.status == "pending_acceptance") {
        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, 0)
        }
        actionsRow.addView(actionButton("Reject", Color.rgb(132, 136, 148)) {
            updateSellerOrder(order, "rejected")
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(0, 0, dp(8), 0) })
        actionsRow.addView(actionButton("Approve", Color.rgb(40, 119, 240)) {
            updateSellerOrder(order, "accepted")
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(8), 0, 0, 0) })
        card.addView(actionsRow)
    } else {
        order.status.nextSellerAction()?.let { (label, nextStatus) ->
            card.addView(actionButton(label, Color.rgb(40, 119, 240)) {
                updateSellerOrder(order, nextStatus)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
                setMargins(0, dp(10), 0, 0)
            })
        }
    }
    return card
}

internal fun MainActivity.sellerFlowRouteCard(status: String): View {
    val route = listOf(
        "pending_acceptance" to "To approve",
        "accepted" to "To pack",
        "packed" to "Marked as packed",
        "warehouse_transfer" to "Transfer to warehouse",
        "logistics_handover" to "Deliver to logistics 3rd party",
        "shipped" to "Shipped",
        "delivered" to "Delivered"
    )
    val activeIndex = route.indexOfFirst { it.first == status }.coerceAtLeast(0)
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    card.addView(TextView(this).apply {
        text = "Seller Flow Route"
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 18f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    })
    route.forEachIndexed { index, (_, label) ->
        val isActive = index == activeIndex
        val isDone = index < activeIndex
        card.addView(TextView(this).apply {
            text = "${if (isDone) "[x]" else if (isActive) "[>]" else "[ ]"}  $label"
            setTextColor(
                when {
                    isActive -> Color.rgb(40, 119, 240)
                    isDone -> Color.rgb(40, 119, 240)
                    else -> Color.rgb(132, 136, 148)
                }
            )
            textSize = 15f
            typeface = if (isActive) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
            setPadding(0, dp(8), 0, 0)
        })
    }
    return card
}

internal fun MainActivity.sellerCenterHero(seller: SellerProfile): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.bg_seller_card)
        setPadding(dp(18), dp(18), dp(18), dp(18))
    }
    val top = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
    }
    top.addView(TextView(this).apply {
        text = seller.shopName.take(1).uppercase()
        setTextColor(Color.WHITE)
        textSize = 24f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        gravity = android.view.Gravity.CENTER
        background = GradientDrawable().apply {
            setColor(Color.rgb(40, 119, 240))
            shape = GradientDrawable.OVAL
        }
    }, LinearLayout.LayoutParams(dp(64), dp(64)))
    top.addView(LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), 0, 0, 0)
        addView(TextView(context).apply {
            text = seller.shopName
            setTextColor(Color.rgb(26, 28, 36))
            textSize = 20f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        addView(TextView(context).apply {
            text = "Lv.0   Followers 0"
            setTextColor(Color.rgb(132, 136, 148))
            textSize = 14f
            setPadding(0, dp(4), 0, 0)
        })
    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    top.addView(TextView(this).apply {
        text = "Edit Shop >"
        setTextColor(Color.rgb(40, 119, 240))
        textSize = 14f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setPadding(dp(8), dp(8), 0, dp(8))
        setOnClickListener { showSellerProfileEdit() }
    })
    card.addView(top)

    card.addView(TextView(this).apply {
        text = "Pickup: ${seller.pickupAddress.ifBlank { "No pickup address" }}\nPhone: ${seller.phone.ifBlank { "No seller phone" }}"
        setTextColor(Color.rgb(80, 84, 96))
        textSize = 14f
        setPadding(0, dp(14), 0, 0)
    })

    val metrics = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(20), 0, 0)
    }
    listOf("Revenue", "Visitors", "Conversion Rate").forEach { label ->
        metrics.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            addView(TextView(context).apply {
                text = "-"
                setTextColor(Color.rgb(26, 28, 36))
                textSize = 22f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                gravity = android.view.Gravity.CENTER
            })
            addView(TextView(context).apply {
                text = "$label >"
                setTextColor(Color.rgb(132, 136, 148))
                textSize = 13f
                gravity = android.view.Gravity.CENTER
                setPadding(0, dp(4), 0, 0)
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    }
    card.addView(metrics)
    return card
}

internal fun MainActivity.sellerOrderSummaryCard(orders: List<SellerOrder>): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.bg_seller_card)
        setPadding(dp(16), dp(16), dp(16), dp(16))
    }
    card.addView(TextView(this).apply {
        text = "Order"
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 18f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    })
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(14), 0, 0)
    }
    val buckets = listOf(
        "To Process" to orders.count { it.status == "pending_acceptance" },
        "Shipping" to orders.count { it.status in setOf("accepted", "packed", "warehouse_transfer", "logistics_handover", "ready_to_ship", "shipped") },
        "Return" to orders.count { it.returnStatus != "none" || it.status == "return_requested" },
        "Review" to orders.count { it.status == "delivered" }
    )
    buckets.forEach { (label, count) ->
        row.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            addView(TextView(context).apply {
                text = count.toString()
                setTextColor(if (count > 0) Color.RED else Color.rgb(26, 28, 36))
                textSize = 21f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
            addView(TextView(context).apply {
                text = "$label >"
                setTextColor(Color.rgb(132, 136, 148))
                textSize = 13f
                setPadding(0, dp(6), 0, 0)
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    }
    card.addView(row)
    return card
}

internal fun MainActivity.sellerChecklistCard(): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            setColor(Color.rgb(55, 112, 238))
            cornerRadius = dp(14).toFloat()
        }
        setPadding(dp(16), dp(16), dp(16), dp(16))
    }
    card.addView(TextView(this).apply {
        text = "Start your business right now!"
        setTextColor(Color.WHITE)
        textSize = 18f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    })
    val steps = listOf("Add Email", "Add pick-up address", "Add ID & Bank documents", "Upload products")
    steps.forEachIndexed { index, label ->
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(if (index == 0) Color.WHITE else Color.rgb(49, 94, 205))
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        row.addView(TextView(this).apply {
            text = (index + 1).toString()
            setTextColor(if (index == 0) Color.rgb(40, 119, 240) else Color.WHITE)
            textSize = 18f
            gravity = android.view.Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (index == 0) Color.rgb(235, 243, 255) else Color.TRANSPARENT)
                setStroke(dp(1), if (index == 0) Color.rgb(235, 243, 255) else Color.WHITE)
            }
        }, LinearLayout.LayoutParams(dp(46), dp(46)))
        row.addView(TextView(this).apply {
            text = label
            setTextColor(if (index == 0) Color.rgb(26, 28, 36) else Color.WHITE)
            textSize = 16f
            setPadding(dp(14), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (index == steps.lastIndex) {
            row.setOnClickListener { showSellerProducts() }
        }
        card.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins(0, dp(12), 0, 0)
        })
    }
    return card
}

internal fun MainActivity.addProductCard(seller: SellerProfile): View {
    val root = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    root.addView(sellerWarningCard(), cardParams())

    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.bg_seller_card)
        setPadding(0, 0, 0, 0)
    }
    val selectedImageUris = mutableListOf<Uri>()
    card.addView(sellerProductImageSection(selectedImageUris))
    val nameInput = sellerInlineInput(card, "Product Name(English)", "Ex.Nikon Coolpix A300 Digital Camera", required = true)
    val tagInput = sellerInlineInput(card, "Category", "Set", required = true).apply {
        isFocusable = false
        isCursorVisible = false
        setOnClickListener { showSellerCategoryPicker(this) }
    }
    val brandInput = sellerInlineInput(card, "Brand", "No Brand")
    val variants = mutableListOf<String>()
    card.addView(sellerVariantsSection(variants))
    val priceInput = sellerInlineInput(card, "Price(PHP)", "PHP", required = true, type = InputType.TYPE_CLASS_NUMBER)
    val stockInput = sellerInlineInput(card, "Stock", "0", required = true, type = InputType.TYPE_CLASS_NUMBER)
    card.addView(sellerSwitchRow("Availability", true))
    card.addView(sellerSwitchRow("Special Price", false))
    root.addView(card, cardParams())

    val logistics = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.bg_seller_card)
    }
    sellerReadonlyRow(logistics, "Shipping Information", "Set", required = true)
    sellerReadonlyRow(logistics, "Warranty Information", "Set")
    val descriptionInput = sellerInlineInput(logistics, "Description", "Set")
    root.addView(logistics, cardParams())

    root.addView(TextView(this).apply {
        text = "By clicking Submit, you acknowledge and agree to the terms and conditions governing the use of AI Services"
        setTextColor(Color.rgb(132, 136, 148))
        textSize = 13f
        gravity = android.view.Gravity.CENTER
        setPadding(dp(10), dp(8), dp(10), dp(8))
    })

    val actions = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(8), 0, 0)
    }
    actions.addView(Button(this).apply {
        text = "Save as Draft"
        isAllCaps = false
        textSize = 17f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setTextColor(Color.rgb(40, 119, 240))
        setBackgroundResource(R.drawable.bg_seller_outline_button)
        setOnClickListener {
            Toast.makeText(this@addProductCard, "Draft kept on this page.", Toast.LENGTH_SHORT).show()
        }
    }, LinearLayout.LayoutParams(0, dp(58), 1f).apply { setMargins(0, 0, dp(8), 0) })
    actions.addView(Button(this).apply {
        text = "Publish Product"
        isAllCaps = false
        textSize = 17f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        setBackgroundResource(R.drawable.bg_seller_primary_button)
        setOnClickListener {
            listOf(nameInput, tagInput, priceInput, stockInput, descriptionInput).forEach { it.clearValidationError() }
            if (!nameInput.requireMinimumLength("Enter the product name.", 2)) return@setOnClickListener
            if (!tagInput.requireMinimumLength("Select a product category.", 1)) return@setOnClickListener
            if (!priceInput.requirePositiveLong("Enter a price greater than zero.")) return@setOnClickListener
            if (!stockInput.requireNonNegativeLong("Enter available stock, or 0 if unavailable.")) return@setOnClickListener

            val name = nameInput.text.toString().trim()
            val price = priceInput.text.toString().trim().toLongOrNull() ?: 0
            val stock = stockInput.text.toString().trim().toLongOrNull() ?: 0
            val tag = tagInput.text.toString().trim()
            val brand = brandInput.text.toString().trim()
            val description = descriptionInput.text.toString().trim()
            val imageUri = selectedImageUris.firstOrNull()?.toString().orEmpty()
            store.saveSellerProduct(seller.sellerId, SellerProductForm(name, price, stock, brand.ifBlank { tag }, description, variants.toList(), imageUri)) { success, error ->
                if (success) {
                    Toast.makeText(this@addProductCard, "Product published.", Toast.LENGTH_SHORT).show()
                    showSellerProducts()
                } else {
                    Toast.makeText(this@addProductCard, error ?: "Product save failed.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }, LinearLayout.LayoutParams(0, dp(58), 1f).apply { setMargins(dp(8), 0, 0, 0) })
    root.addView(actions)
    return root
}

internal fun MainActivity.editProductCard(product: Product): View {
    val root = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.bg_seller_card)
        setPadding(0, 0, 0, 0)
    }
    val selectedImageUris = product.imageUrl
        ?.takeIf { it.startsWith("content://") || it.startsWith("file://") }
        ?.let { mutableListOf(Uri.parse(it)) }
        ?: mutableListOf()
    card.addView(sellerProductImageSection(selectedImageUris))

    val nameInput = sellerInlineInput(card, "Product Name(English)", "Product name", required = true).apply {
        setText(product.title)
    }
    val tagInput = sellerInlineInput(card, "Category", "Set", required = true).apply {
        setText(product.tag)
        isFocusable = false
        isCursorVisible = false
        setOnClickListener { showSellerCategoryPicker(this) }
    }
    val brandInput = sellerInlineInput(card, "Brand", "No Brand").apply {
        setText(product.tag)
    }
    val variants = product.variants.toMutableList()
    card.addView(sellerVariantsSection(variants))
    val priceInput = sellerInlineInput(card, "Price(PHP)", "PHP", required = true, type = InputType.TYPE_CLASS_NUMBER).apply {
        setText(product.priceValue.toString())
    }
    val stockInput = sellerInlineInput(card, "Stock", "0", required = true, type = InputType.TYPE_CLASS_NUMBER).apply {
        setText(product.stock.toString())
    }
    card.addView(sellerSwitchRow("Availability", product.stock > 0))
    root.addView(card, cardParams())

    val logistics = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(R.drawable.bg_seller_card)
    }
    val descriptionInput = sellerInlineInput(logistics, "Description", "Set").apply {
        setText(product.description)
    }
    root.addView(logistics, cardParams())

    val actions = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(8), 0, 0)
    }
    actions.addView(Button(this).apply {
        text = "Cancel"
        isAllCaps = false
        textSize = 17f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setTextColor(Color.rgb(40, 119, 240))
        setBackgroundResource(R.drawable.bg_seller_outline_button)
        setOnClickListener { showSellerProducts() }
    }, LinearLayout.LayoutParams(0, dp(58), 1f).apply { setMargins(0, 0, dp(8), 0) })
    actions.addView(Button(this).apply {
        text = "Save Changes"
        isAllCaps = false
        textSize = 17f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        setBackgroundResource(R.drawable.bg_seller_primary_button)
        setOnClickListener {
            listOf(nameInput, tagInput, priceInput, stockInput, descriptionInput).forEach { it.clearValidationError() }
            if (!nameInput.requireMinimumLength("Enter the product name.", 2)) return@setOnClickListener
            if (!tagInput.requireMinimumLength("Select a product category.", 1)) return@setOnClickListener
            if (!priceInput.requirePositiveLong("Enter a price greater than zero.")) return@setOnClickListener
            if (!stockInput.requireNonNegativeLong("Enter available stock, or 0 if unavailable.")) return@setOnClickListener

            val name = nameInput.text.toString().trim()
            val price = priceInput.text.toString().trim().toLongOrNull() ?: 0
            val stock = stockInput.text.toString().trim().toLongOrNull() ?: 0
            val tag = tagInput.text.toString().trim()
            val brand = brandInput.text.toString().trim()
            val description = descriptionInput.text.toString().trim()
            val imageUri = selectedImageUris.firstOrNull()?.toString() ?: product.imageUrl.orEmpty()
            store.updateSellerProduct(product.documentId, SellerProductForm(name, price, stock, brand.ifBlank { tag }, description, variants.toList(), imageUri)) { success, error ->
                if (success) {
                    Toast.makeText(this@editProductCard, "Product updated.", Toast.LENGTH_SHORT).show()
                    showSellerProducts()
                } else {
                    Toast.makeText(this@editProductCard, error ?: "Product update failed.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }, LinearLayout.LayoutParams(0, dp(58), 1f).apply { setMargins(dp(8), 0, 0, 0) })
    root.addView(actions)
    return root
}

internal fun MainActivity.sellerWarningCard(): View {
    return LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        setBackgroundResource(R.drawable.bg_seller_warning)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        addView(TextView(context).apply {
            text = "!"
            setTextColor(Color.rgb(40, 119, 240))
            textSize = 20f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = android.view.Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(32), ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(TextView(context).apply {
            text = "Did you check the category suggestion?\nMis-categorized products might be penalized."
            setTextColor(Color.rgb(26, 28, 36))
            textSize = 14f
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    }
}

internal fun MainActivity.showSellerCategoryPicker(target: EditText) {
    Toast.makeText(this, "Loading categories...", Toast.LENGTH_SHORT).show()
    store.loadProductCategories { categories, error ->
        when {
            error != null -> Toast.makeText(this, error, Toast.LENGTH_LONG).show()
            categories.isEmpty() -> Toast.makeText(this, "No categories found.", Toast.LENGTH_SHORT).show()
            else -> {
                val labels = categories.map { category ->
                    if (category.subcategories.isEmpty()) category.name else "${category.name} (${category.subcategories.size})"
                }.toTypedArray()
                AlertDialog.Builder(this)
                    .setTitle("Select Category")
                    .setItems(labels) { _, index ->
                        val category = categories[index]
                        if (category.subcategories.isEmpty()) {
                            target.setText(category.name)
                        } else {
                            showSellerSubcategoryPicker(target, category)
                        }
                    }
                    .show()
            }
        }
    }
}

internal fun MainActivity.showSellerSubcategoryPicker(target: EditText, category: ProductCategory) {
    val subcategoryLabels = category.subcategories.toTypedArray()
    AlertDialog.Builder(this)
        .setTitle(category.name)
        .setItems(subcategoryLabels) { _, index ->
            target.setText("${category.name} > ${category.subcategories[index]}")
        }
        .setNegativeButton("Use Category") { _, _ ->
            target.setText(category.name)
        }
        .show()
}

internal fun MainActivity.sellerVariantsSection(variants: MutableList<String>): View {
    val section = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    val list = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    val input = EditText(this).apply {
        hint = "Add variant, e.g. Red, XL, 128GB"
        inputType = InputType.TYPE_CLASS_TEXT
        textSize = 15f
        setTextColor(Color.rgb(26, 28, 36))
        setHintTextColor(Color.rgb(132, 136, 148))
        setPadding(dp(12), 0, dp(12), 0)
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            setStroke(dp(1), Color.rgb(231, 234, 240))
            cornerRadius = dp(8).toFloat()
        }
    }

    fun renderVariants() {
        list.removeAllViews()
        if (variants.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "No variants added"
                setTextColor(Color.rgb(132, 136, 148))
                textSize = 13f
                setPadding(0, dp(8), 0, 0)
            })
            return
        }
        variants.forEachIndexed { index, variant ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                background = GradientDrawable().apply {
                    setColor(Color.rgb(243, 247, 255))
                    setStroke(dp(1), Color.rgb(210, 222, 245))
                    cornerRadius = dp(8).toFloat()
                }
                setPadding(dp(12), 0, dp(8), 0)
            }
            row.addView(TextView(this).apply {
                text = variant
                setTextColor(Color.rgb(45, 71, 120))
                textSize = 15f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(TextView(this).apply {
                text = "Remove"
                setTextColor(Color.rgb(220, 72, 85))
                textSize = 13f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setPadding(dp(10), dp(8), dp(4), dp(8))
                setOnClickListener {
                    variants.removeAt(index)
                    renderVariants()
                }
            })
            list.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)).apply {
                setMargins(0, dp(8), 0, 0)
            })
        }
    }

    section.addView(TextView(this).apply {
        text = "Variants"
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 18f
    })
    val addRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        setPadding(0, dp(10), 0, 0)
    }
    addRow.addView(input, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
        setMargins(0, 0, dp(8), 0)
    })
    addRow.addView(Button(this).apply {
        text = "Add"
        isAllCaps = false
        textSize = 14f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        setBackgroundResource(R.drawable.bg_seller_primary_button)
        setOnClickListener {
            val nextVariant = input.text.toString().trim()
            when {
                nextVariant.isBlank() -> {
                    input.error = "Enter a variant first."
                    input.requestFocus()
                }
                variants.any { it.equals(nextVariant, ignoreCase = true) } -> {
                    input.error = "Variant already added."
                    input.requestFocus()
                }
                else -> {
                    input.clearValidationError()
                    variants.add(nextVariant)
                    input.text?.clear()
                    renderVariants()
                }
            }
        }
    }, LinearLayout.LayoutParams(dp(82), dp(48)))
    section.addView(addRow)
    section.addView(list)
    renderVariants()
    return section
}

internal fun MainActivity.sellerProductImageSection(selectedImageUris: MutableList<Uri>): View {
    val section = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
    }
    val title = TextView(this).apply {
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 18f
    }
    val slots = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(12), 0, 0)
    }

    fun renderSlots() {
        title.text = "Product Image (${selectedImageUris.size}/8) *"
        slots.removeAllViews()
        selectedImageUris.forEachIndexed { index, uri ->
            slots.addView(FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    setColor(Color.rgb(230, 236, 246))
                    cornerRadius = dp(8).toFloat()
                }
                addView(ImageView(context).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageURI(uri)
                }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                addView(TextView(context).apply {
                    text = if (index == 0) "Cover\nImage" else "Image ${index + 1}"
                    setTextColor(Color.WHITE)
                    textSize = 12f
                    gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
                    setPadding(0, 0, 0, dp(8))
                    setBackgroundColor(Color.argb(70, 0, 0, 0))
                }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                addView(TextView(context).apply {
                    text = "x"
                    setTextColor(Color.WHITE)
                    textSize = 14f
                    gravity = android.view.Gravity.CENTER
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.rgb(220, 72, 85))
                    }
                    setOnClickListener {
                        selectedImageUris.removeAt(index)
                        renderSlots()
                    }
                }, FrameLayout.LayoutParams(dp(24), dp(24), android.view.Gravity.TOP or android.view.Gravity.END))
            }, LinearLayout.LayoutParams(dp(74), dp(74)).apply {
                setMargins(0, 0, dp(10), 0)
            })
        }
        slots.addView(TextView(this).apply {
            text = "+\nImage"
            setTextColor(Color.rgb(132, 136, 148))
            textSize = 14f
            gravity = android.view.Gravity.CENTER
            setBackgroundResource(R.drawable.bg_seller_upload_slot)
            setOnClickListener {
                pickProductImages { uris ->
                    val remainingSlots = 8 - selectedImageUris.size
                    selectedImageUris.addAll(uris.take(remainingSlots))
                    renderSlots()
                }
            }
        }, LinearLayout.LayoutParams(dp(74), dp(74)))
    }

    section.addView(title)
    section.addView(slots)
    renderSlots()
    return section
}

internal fun MainActivity.sellerInlineInput(
    parent: LinearLayout,
    label: String,
    hintText: String,
    required: Boolean = false,
    type: Int = InputType.TYPE_CLASS_TEXT
): EditText {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    val header = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
    }
    header.addView(TextView(this).apply {
        text = if (required) "$label *" else label
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 18f
    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    if (label == "Product Name(English)" || label == "Brand") {
        header.addView(TextView(this).apply {
            text = "Re-Generate"
            setTextColor(Color.rgb(40, 119, 240))
            textSize = 14f
        })
    }
    row.addView(header)
    val input = EditText(this).apply {
        hint = hintText
        inputType = type
        minLines = if (label == "Description") 3 else 1
        maxLines = if (label == "Description") 5 else 1
        setTextColor(Color.rgb(26, 28, 36))
        setHintTextColor(Color.rgb(190, 194, 202))
        textSize = 15f
        background = null
        setPadding(0, dp(6), 0, 0)
    }
    row.addView(input)
    parent.addView(row)
    parent.addView(View(this).apply {
        setBackgroundColor(Color.rgb(238, 241, 246))
    }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))
    return input
}

internal fun MainActivity.sellerReadonlyRow(
    parent: LinearLayout,
    label: String,
    value: String,
    required: Boolean = false
) {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(18), dp(16), dp(18))
    }
    row.addView(TextView(this).apply {
        text = if (required) "$label *" else label
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 18f
    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    row.addView(TextView(this).apply {
        text = "$value >"
        setTextColor(Color.rgb(190, 194, 202))
        textSize = 15f
    })
    parent.addView(row)
    parent.addView(View(this).apply {
        setBackgroundColor(Color.rgb(238, 241, 246))
    }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))
}

internal fun MainActivity.sellerSwitchRow(label: String, checked: Boolean): View {
    return LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        addView(TextView(context).apply {
            text = label
            setTextColor(Color.rgb(26, 28, 36))
            textSize = 18f
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(Switch(context).apply {
            isChecked = checked
        })
    }
}

internal fun MainActivity.sellerProductCard(product: Product): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    card.addView(orderHeader(product.title, product.price))
    card.addView(orderDetail("${product.tag}  Sold: ${product.sold}"))
    card.addView(orderDetail(product.description.ifBlank { "No description yet." }))
    val stockInput = formInput("Stock", InputType.TYPE_CLASS_NUMBER).apply {
        setText(product.stock.toString())
    }
    card.addView(stockInput)
    val actions = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(8), 0, 0)
    }
    actions.addView(actionButton("Edit", Color.rgb(40, 119, 240)) {
        showSellerProductEdit(product)
    }, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
        setMargins(0, 0, dp(8), 0)
    })
    actions.addView(actionButton("Save Stock", Color.rgb(40, 119, 240)) {
            val nextStock = stockInput.text.toString().trim().toLongOrNull()
            if (nextStock == null) {
                stockInput.error = "Enter a stock quantity."
                stockInput.requestFocus()
                return@actionButton
            }
            store.updateSellerProductStock(product.documentId, nextStock) { success, error ->
                if (success) {
                    Toast.makeText(this, "Stock updated.", Toast.LENGTH_SHORT).show()
                    showSellerProducts()
                } else {
                    Toast.makeText(this, error ?: "Stock update failed.", Toast.LENGTH_LONG).show()
                }
            }
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            setMargins(dp(8), 0, 0, 0)
        })
    card.addView(actions)
    return card
}

internal fun MainActivity.formInput(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT): EditText {
    return EditText(this).apply {
        hint = hintText
        inputType = type
        textSize = 16f
        setTextColor(Color.rgb(26, 28, 36))
        setHintTextColor(Color.rgb(132, 136, 148))
        setPadding(dp(14), 0, dp(14), 0)
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            setStroke(dp(1), Color.rgb(231, 234, 240))
            cornerRadius = dp(8).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply {
            setMargins(0, dp(12), 0, 0)
        }
    }
}

internal fun MainActivity.updateSellerOrder(order: SellerOrder, status: String, returnToDetail: Boolean = false) {
    store.updateSellerOrderStatus(order.sellerId, order.orderId, status) { success, error ->
        if (success) {
            Toast.makeText(this, "Order ${status.sellerStatusLabel().lowercase()}. Buyer status updated.", Toast.LENGTH_SHORT).show()
            if (returnToDetail) {
                showSellerOrderDetail(
                    order.copy(
                        status = status,
                        actionRequired = false,
                        payoutStatus = when (status) {
                            "delivered" -> "ready_for_payout"
                            "cancelled" -> "cancelled"
                            "return_requested" -> "on_hold"
                            "refunded" -> "refunded"
                            else -> order.payoutStatus
                        },
                        cancellationStatus = if (status == "cancelled" || status == "rejected") "cancelled" else order.cancellationStatus,
                        returnStatus = when (status) {
                            "return_requested" -> "requested"
                            "refunded" -> "refunded"
                            else -> order.returnStatus
                        },
                        paymentStatus = if (status == "refunded") "refunded" else order.paymentStatus
                    )
                )
            } else {
                showSellerOrders()
            }
        } else {
            Toast.makeText(this, error ?: "Order update failed.", Toast.LENGTH_LONG).show()
        }
    }
}
