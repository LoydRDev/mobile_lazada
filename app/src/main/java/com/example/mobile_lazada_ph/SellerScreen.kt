package com.example.mobile_lazada_ph

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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

// Screens: screen_seller_onboarding.xml, screen_seller_orders.xml,
//          screen_seller_products.xml, screen_order_detail.xml (seller side)

internal fun MainActivity.openSellerCenter() {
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
        val shopName = view.findViewById<EditText>(R.id.seller_shop_name).text.toString().trim()
        val pickupAddress = view.findViewById<EditText>(R.id.seller_pickup_address).text.toString().trim()
        val phone = view.findViewById<EditText>(R.id.seller_phone).text.toString().trim()
        if (shopName.length < 2 || pickupAddress.length < 6 || phone.length < 8) {
            Toast.makeText(this, "Enter shop name, pickup address, and phone.", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }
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
        onBack = ::returnToAccount
    )
    view.findViewById<View>(R.id.seller_products_button).setOnClickListener { showSellerProducts() }
    val ordersContainer = view.findViewById<LinearLayout>(R.id.seller_orders_container)
    ordersContainer.removeAllViews()
    ordersContainer.addView(sellerCenterHero(seller), cardParams())
    ordersContainer.addView(statusText("Loading incoming orders..."))

    store.loadSellerOrders(seller.sellerId) { orders, error ->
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
    }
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

internal fun MainActivity.showSellerOrderDetail(order: SellerOrder) {
    val view = showLayout(
        layoutRes = R.layout.screen_order_detail,
        showBottomNavigation = false,
        title = "Seller Order",
        onBack = ::showSellerOrders
    )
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
    detailContainer.addView(sectionCard("Customer", listOf(
        "Name" to order.customerName,
        "Phone" to order.customerPhone,
        "Address" to order.address.ifBlank { "No delivery address" }
    )), cardParams())
    detailContainer.addView(sectionCard("Items", order.items.map {
        "${it.quantity}x ${it.name}" to it.subtotal.toPesoText()
    } + ("Total" to order.subtotal.toPesoText())), cardParams())

    if (order.status == "pending_acceptance") {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(actionButton("Reject", Color.rgb(132, 136, 148)) {
            updateSellerOrder(order, "rejected", returnToDetail = true)
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(0, 0, dp(8), 0) })
        row.addView(actionButton("Accept", Color.rgb(232, 79, 136)) {
            updateSellerOrder(order, "accepted", returnToDetail = true)
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(dp(8), 0, 0, 0) })
        actions.addView(row)
    } else {
        order.status.nextSellerAction()?.let { (label, nextStatus) ->
            actions.addView(actionButton(label, Color.rgb(232, 79, 136)) {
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
        actions.addView(actionButton("Approve Refund", Color.rgb(232, 79, 136)) {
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
        actionsRow.addView(actionButton("Accept", Color.rgb(232, 79, 136)) {
            updateSellerOrder(order, "accepted")
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(8), 0, 0, 0) })
        card.addView(actionsRow)
    } else {
        order.status.nextSellerAction()?.let { (label, nextStatus) ->
            card.addView(actionButton(label, Color.rgb(232, 79, 136)) {
                updateSellerOrder(order, nextStatus)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
                setMargins(0, dp(10), 0, 0)
            })
        }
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
        text = "More Data >"
        setTextColor(Color.rgb(132, 136, 148))
        textSize = 14f
    })
    card.addView(top)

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
        "Shipping" to orders.count { it.status in setOf("accepted", "packed", "ready_to_ship", "shipped") },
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
    card.addView(sellerProductImageSection())
    val nameInput = sellerInlineInput(card, "Product Name(English)", "Ex.Nikon Coolpix A300 Digital Camera", required = true)
    val tagInput = sellerInlineInput(card, "Category", "Set", required = true)
    val brandInput = sellerInlineInput(card, "Brand", "No Brand")
    val variantsInput = sellerInlineInput(card, "Variants", "Add Variations")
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
        val name = nameInput.text.toString().trim()
        val price = priceInput.text.toString().trim().toLongOrNull() ?: 0
        val stock = stockInput.text.toString().trim().toLongOrNull() ?: 0
        val tag = tagInput.text.toString().trim()
        val brand = brandInput.text.toString().trim()
        val description = descriptionInput.text.toString().trim()
        val variants = variantsInput.text.toString().split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (name.length < 2 || tag.isBlank() || price <= 0 || stock < 0) {
            Toast.makeText(this@addProductCard, "Complete product name, category, price, and stock.", Toast.LENGTH_SHORT).show()
            return@setOnClickListener
        }
        store.saveSellerProduct(seller.sellerId, SellerProductForm(name, price, stock, brand.ifBlank { tag }, description, variants)) { success, error ->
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

internal fun MainActivity.sellerWarningCard(): View {
    return LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        setBackgroundResource(R.drawable.bg_seller_warning)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        addView(TextView(context).apply {
            text = "!"
            setTextColor(Color.rgb(245, 165, 45))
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

internal fun MainActivity.sellerProductImageSection(): View {
    var imageCount = 0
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
        title.text = "Product Image ($imageCount/8) *"
        slots.removeAllViews()
        repeat(imageCount) { index ->
            slots.addView(FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    setColor(Color.rgb(230 - index * 10, 236, 246))
                    cornerRadius = dp(8).toFloat()
                }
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
                        imageCount = (imageCount - 1).coerceAtLeast(0)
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
                imageCount = (imageCount + 1).coerceAtMost(8)
                renderSlots()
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
    val stockInput = formInput("Stock", InputType.TYPE_CLASS_NUMBER).apply {
        setText(product.stock.toString())
    }
    card.addView(stockInput)
    card.addView(actionButton("Save Stock", Color.rgb(232, 79, 136)) {
        val nextStock = stockInput.text.toString().trim().toLongOrNull()
        if (nextStock == null) {
            Toast.makeText(this, "Enter a stock quantity.", Toast.LENGTH_SHORT).show()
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
    }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
        setMargins(0, dp(8), 0, 0)
    })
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
