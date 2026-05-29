package com.example.mobile_lazada_ph

import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

// Screens: screen_buyer_orders.xml, screen_order_detail.xml (buyer side)

internal fun MainActivity.showBuyerOrders() {
    val view = showLayout(
        layoutRes = R.layout.screen_buyer_orders,
        showBottomNavigation = false,
        title = "My Orders",
        onBack = ::returnToAccount
    )
    val ordersContainer = view.findViewById<LinearLayout>(R.id.buyer_orders_container)
    ordersContainer.removeAllViews()
    ordersContainer.addView(statusText("Loading order status..."))

    activeStoreListeners.add(store.listenBuyerOrders { orders, error ->
        ordersContainer.removeAllViews()
        when {
            error != null -> ordersContainer.addView(statusText(error))
            orders.isEmpty() -> ordersContainer.addView(statusText("No orders yet. Checkout from cart to create a buyer-visible order."))
            else -> orders.forEach { order ->
                ordersContainer.addView(buyerOrderCard(order), cardParams())
            }
        }
    })
}

internal fun MainActivity.showToPayOrders() {
    showOrderBucket(
        layoutRes = R.layout.screen_to_pay,
        containerId = R.id.to_pay_container,
        title = "To Pay",
        emptyMessage = "No orders waiting for payment.",
        filter = { order ->
            order.paymentStatus != "paid" &&
                order.status !in setOf("cancelled", "seller_rejected", "refunded")
        }
    )
}

internal fun MainActivity.showToShipOrders() {
    showOrderBucket(
        layoutRes = R.layout.screen_to_ship,
        containerId = R.id.to_ship_container,
        title = "To Ship",
        emptyMessage = "No orders waiting for seller shipment.",
        filter = { order ->
            order.status in setOf("pending_seller_acceptance", "seller_accepted", "packed", "warehouse_transfer", "logistics_handover", "ready_to_ship")
        }
    )
}

internal fun MainActivity.showToReceiveOrders() {
    showOrderBucket(
        layoutRes = R.layout.screen_to_receive,
        containerId = R.id.to_receive_container,
        title = "To Receive",
        emptyMessage = "No orders currently out for delivery.",
        filter = { order ->
            order.status in setOf("logistics_handover", "ready_to_ship", "shipped")
        }
    )
}

internal fun MainActivity.showReturnOrders() {
    showOrderBucket(
        layoutRes = R.layout.screen_returns,
        containerId = R.id.returns_container,
        title = "Returns",
        emptyMessage = "No return or refund requests.",
        filter = { order ->
            order.returnStatus != "none" || order.status in setOf("return_requested", "refunded")
        }
    )
}

internal fun MainActivity.showCompletedOrders() {
    val view = showLayout(
        layoutRes = R.layout.screen_completed_orders,
        showBottomNavigation = false,
        title = "Order Completed",
        onBack = ::returnToAccount
    )
    bindOrderTabs(view)
    val ordersContainer = view.findViewById<LinearLayout>(R.id.completed_orders_container)
    ordersContainer.removeAllViews()
    ordersContainer.addView(statusText("Loading completed orders..."))

    activeStoreListeners.add(store.listenBuyerOrders { orders, error ->
        val completedOrders = orders.filter { order ->
            order.status == "completed" || (order.status == "delivered" && order.returnStatus == "none")
        }
        ordersContainer.removeAllViews()
        when {
            error != null -> ordersContainer.addView(statusText(error))
            completedOrders.isEmpty() -> ordersContainer.addView(statusText("No completed order transactions yet."))
            else -> completedOrders.forEach { order ->
                ordersContainer.addView(buyerOrderCard(order), cardParams())
            }
        }
    })
}

private fun MainActivity.showOrderBucket(
    layoutRes: Int,
    containerId: Int,
    title: String,
    emptyMessage: String,
    filter: (BuyerOrder) -> Boolean
) {
    val view = showLayout(
        layoutRes = layoutRes,
        showBottomNavigation = false,
        title = title,
        onBack = ::returnToAccount
    )
    bindOrderTabs(view)

    val ordersContainer = view.findViewById<LinearLayout>(containerId)
    ordersContainer.removeAllViews()
    ordersContainer.addView(statusText("Loading $title orders..."))

    activeStoreListeners.add(store.listenBuyerOrders { orders, error ->
        val filteredOrders = orders.filter(filter)
        ordersContainer.removeAllViews()
        when {
            error != null -> ordersContainer.addView(statusText(error))
            filteredOrders.isEmpty() -> ordersContainer.addView(statusText(emptyMessage))
            else -> filteredOrders.forEach { order ->
                ordersContainer.addView(buyerOrderCard(order), cardParams())
            }
        }
    })
}

private fun MainActivity.bindOrderTabs(view: View) {
    view.findViewById<View?>(R.id.tab_to_pay)?.setOnClickListener { showToPayOrders() }
    view.findViewById<View?>(R.id.tab_to_ship)?.setOnClickListener { showToShipOrders() }
    view.findViewById<View?>(R.id.tab_to_receive)?.setOnClickListener { showToReceiveOrders() }
    view.findViewById<View?>(R.id.tab_completed)?.setOnClickListener { showCompletedOrders() }
    view.findViewById<View?>(R.id.tab_returns)?.setOnClickListener { showReturnOrders() }
}

internal fun MainActivity.showBuyerOrderDetail(order: BuyerOrder) {
    val view = showLayout(
        layoutRes = R.layout.screen_order_detail,
        showBottomNavigation = false,
        title = "Order Tracking",
        onBack = ::showBuyerOrders
    )
    val detailContainer = view.findViewById<LinearLayout>(R.id.order_detail_container)
    val actions = view.findViewById<LinearLayout>(R.id.order_detail_actions)
    detailContainer.removeAllViews()
    actions.removeAllViews()
    actions.visibility = View.VISIBLE

    detailContainer.addView(sectionCard("Order ${order.orderId}", listOf(
        "Status" to order.status.buyerStatusLabel(),
        "Payment" to "${order.paymentMethod.paymentMethodLabel()} - ${order.paymentStatus.paymentStatusLabel()}"
    )))
    detailContainer.addView(trackingCard(order.status), cardParams())
    detailContainer.addView(sectionCard("Delivery", listOf(
        "Address" to order.address.ifBlank { "No delivery address" },
        "Shipping Fee" to order.shippingFee.toPesoText(),
        "ETA" to order.deliveryEta
    )), cardParams())
    if (order.sellerStatuses.isNotEmpty()) {
        detailContainer.addView(sectionCard("Seller Status", order.sellerStatuses.entries.map { (sellerId, status) ->
            sellerId to status.sellerStatusLabel()
        }), cardParams())
    }
    detailContainer.addView(sectionCard("Items", order.items.map {
        "${it.quantity}x ${it.name}" to it.subtotal.toPesoText()
    } + listOf(
        "Subtotal" to order.subtotal.toPesoText(),
        "Voucher" to order.voucherCode.ifBlank { "None" },
        "Discount" to "-${order.discount.toPesoText()}",
        "Total" to order.total.toPesoText()
    )), cardParams())
    val historyContainer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }
    historyContainer.addView(statusText("Loading order history..."))
    detailContainer.addView(historyContainer, cardParams())
    activeStoreListeners.add(store.listenOrderEvents(order.orderId) { events, error ->
        historyContainer.removeAllViews()
        when {
            error != null -> historyContainer.addView(statusText(error))
            events.isEmpty() -> historyContainer.addView(statusText("No order history yet."))
            else -> historyContainer.addView(orderHistoryCard(events))
        }
    })

    if (order.status == "pending_seller_acceptance" || order.status == "seller_accepted") {
        actions.addView(actionButton("Cancel Order", Color.rgb(132, 136, 148)) {
            updateBuyerOrder(order, "cancelled")
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)))
    }
    if (order.status == "delivered" && order.returnStatus == "none") {
        actions.addView(actionButton("Order Received", Color.rgb(40, 119, 240)) {
            updateBuyerOrder(order, "completed")
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)).apply {
            setMargins(0, 0, 0, dp(10))
        })
        actions.addView(actionButton("Request Return/Refund", Color.rgb(232, 79, 136)) {
            updateBuyerOrder(order, "return_requested")
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)))
    }
    if (actions.childCount == 0) {
        actions.visibility = View.GONE
    }
}

internal fun MainActivity.buyerOrderCard(order: BuyerOrder): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(14), dp(16), dp(14))
        setOnClickListener { showBuyerOrderDetail(order) }
    }
    card.addView(orderHeader("Order ${order.orderId}", order.status.buyerStatusLabel()))
    card.addView(orderDetail("${order.paymentMethod.paymentMethodLabel()} - ${order.paymentStatus.paymentStatusLabel()}"))
    card.addView(orderDetail(order.items.orderLinesText()))
    if (order.sellerStatuses.isNotEmpty()) {
        val sellerText = order.sellerStatuses.entries.joinToString("\n") { (sellerId, status) ->
            "$sellerId: ${status.sellerStatusLabel()}"
        }
        card.addView(orderDetail(sellerText))
    }
    card.addView(orderTotal("Total: ${order.total.toPesoText()}"))
    return card
}

internal fun MainActivity.updateBuyerOrder(order: BuyerOrder, status: String) {
    store.updateBuyerOrderStatus(order, status) { success, error ->
        if (success) {
            Toast.makeText(this, "Order ${status.buyerStatusLabel().lowercase()}.", Toast.LENGTH_SHORT).show()
            showBuyerOrders()
        } else {
            Toast.makeText(this, error ?: "Order update failed.", Toast.LENGTH_LONG).show()
        }
    }
}

private fun String.statusLabel(): String {
    return when {
        isBlank() -> "-"
        startsWith("pending_") || this in setOf("seller_accepted", "seller_rejected") -> buyerStatusLabel()
        else -> sellerStatusLabel()
    }
}

internal fun MainActivity.trackingCard(status: String): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    card.addView(TextView(this).apply {
        text = "Tracking"
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 19f
        typeface = Typeface.DEFAULT_BOLD
    })
    val activeStep = status.trackingStep()
    trackingSteps().forEachIndexed { index, label ->
        card.addView(timelineRow(label, index <= activeStep, index == activeStep))
    }
    return card
}

internal fun MainActivity.orderHistoryCard(events: List<OrderEvent>): View {
    val rows = events.map { event ->
        val actor = when (event.actorRole) {
            "buyer" -> "Buyer"
            "seller" -> "Seller"
            else -> "System"
        }
        val statusText = when {
            event.fromStatus.isNotBlank() && event.toStatus.isNotBlank() -> "${event.fromStatus.statusLabel()} -> ${event.toStatus.statusLabel()}"
            event.toStatus.isNotBlank() -> event.toStatus.statusLabel()
            else -> event.type.replace("_", " ")
        }
        "$actor - $statusText" to event.message.ifBlank { event.type.replace("_", " ") }
    }
    return sectionCard("Order History", rows)
}

internal fun MainActivity.timelineRow(label: String, complete: Boolean, current: Boolean): View {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        setPadding(0, dp(12), 0, 0)
    }
    row.addView(TextView(this).apply {
        text = if (complete) "Done" else "-"
        setTextColor(if (complete) Color.rgb(232, 79, 136) else Color.rgb(132, 136, 148))
        textSize = 13f
        typeface = Typeface.DEFAULT_BOLD
        gravity = android.view.Gravity.CENTER
    }, LinearLayout.LayoutParams(dp(48), dp(34)))
    row.addView(TextView(this).apply {
        text = if (current) "$label  Current" else label
        setTextColor(if (complete) Color.rgb(26, 28, 36) else Color.rgb(132, 136, 148))
        textSize = 16f
        typeface = if (current) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    return row
}
