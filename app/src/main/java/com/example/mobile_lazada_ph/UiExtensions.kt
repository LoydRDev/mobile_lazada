package com.example.mobile_lazada_ph

// Top-level extension functions and pure utilities used across all screens.

internal fun Product.metaText(): String {
    val ratingText = if (rating > 0.0) String.format("%.1f", rating) else "New"
    val soldText = when {
        sold >= 1000 -> String.format("%.1fk sold", sold / 1000.0)
        sold > 0 -> "$sold sold"
        else -> "In stock"
    }
    val discountText = if (discount > 0) " $discount% off" else ""
    return "$ratingText   $soldText$discountText"
}

internal fun DeliveryAddress.addressBookText(): String {
    return "${recipient}   ${phone}\n${line}\n${city}\n${category.ifBlank { "HOME" }}   Default Address"
}

internal fun Long.toPesoText(): String = "P%,d".format(this)

internal fun String.paymentMethodLabel(): String {
    return when (this) {
        "wallet" -> "Lazada Wallet"
        "card" -> "Credit/Debit Card"
        "gcash" -> "GCash"
        "maya" -> "Maya"
        else -> "Cash on Delivery"
    }
}

internal fun String.paymentStatusLabel(): String {
    return when (this) {
        "paid" -> "Paid"
        "failed" -> "Failed"
        "refunded" -> "Refunded"
        else -> "Unpaid"
    }
}

internal fun String.payoutStatusLabel(): String {
    return when (this) {
        "ready_for_payout" -> "Ready for payout"
        "paid_out" -> "Paid out"
        "on_hold" -> "On hold"
        "cancelled" -> "Cancelled"
        "refunded" -> "Refunded"
        else -> "Pending delivery"
    }
}

internal fun String.workflowStatusLabel(): String {
    return when (this) {
        "requested" -> "Requested"
        "approved" -> "Approved"
        "cancelled" -> "Cancelled"
        "refunded" -> "Refunded"
        else -> "None"
    }
}

internal fun String.sellerStatusLabel(): String {
    return when (this) {
        "pending_acceptance" -> "To approve"
        "accepted" -> "To pack"
        "rejected" -> "Rejected"
        "cancelled" -> "Cancelled"
        "return_requested" -> "Return requested"
        "refunded" -> "Refunded"
        "packed" -> "Marked as packed"
        "warehouse_transfer" -> "Transfer to warehouse"
        "logistics_handover" -> "Delivered to 3rd-party logistics"
        "ready_to_ship" -> "Ready to ship"
        "shipped" -> "Shipped"
        "delivered" -> "Delivered"
        "completed" -> "Completed"
        else -> "To approve"
    }
}

internal fun String.nextSellerAction(): Pair<String, String>? {
    return when (this) {
        "accepted" -> "Mark as Packed" to "packed"
        "packed" -> "Transfer to Warehouse" to "warehouse_transfer"
        "warehouse_transfer" -> "Deliver to Logistics 3rd Party" to "logistics_handover"
        "logistics_handover" -> "Mark Shipped" to "shipped"
        "ready_to_ship" -> "Deliver to Logistics 3rd Party" to "logistics_handover"
        "shipped" -> "Mark Delivered" to "delivered"
        else -> null
    }
}

internal fun String.buyerStatusLabel(): String {
    return when (this) {
        "seller_accepted" -> "Seller accepted"
        "seller_rejected" -> "Seller rejected"
        "cancelled" -> "Cancelled"
        "return_requested" -> "Return requested"
        "refunded" -> "Refunded"
        "packed" -> "Packed"
        "warehouse_transfer" -> "Transferred to warehouse"
        "logistics_handover" -> "With logistics partner"
        "ready_to_ship" -> "Ready to ship"
        "shipped" -> "Shipped"
        "delivered" -> "Delivered"
        "completed" -> "Completed"
        else -> "Pending seller acceptance"
    }
}

internal fun List<OrderLine>.orderLinesText(): String {
    if (isEmpty()) return "No item details"
    return joinToString("\n") { item ->
        "${item.quantity}x ${item.name} - ${item.subtotal.toPesoText()}"
    }
}

internal fun trackingSteps(): List<String> {
    return listOf("Placed", "Approved", "Packed", "Warehouse", "Logistics", "Shipped", "Delivered", "Completed", "Return/Refund")
}

internal fun String.trackingStep(): Int {
    return when (this) {
        "seller_accepted" -> 1
        "packed" -> 2
        "warehouse_transfer" -> 3
        "logistics_handover", "ready_to_ship" -> 4
        "shipped" -> 5
        "delivered" -> 6
        "completed" -> 7
        "return_requested", "refunded" -> 8
        else -> 0
    }
}
