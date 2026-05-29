package com.example.mobile_lazada_ph

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

// Screens: screen_home.xml, screen_lazmall.xml, screen_messages.xml, screen_product_detail.xml

internal fun MainActivity.showHome() {
    renderProducts(showLayout(R.layout.screen_home))
}

internal fun MainActivity.showMall() {
    renderProducts(showLayout(R.layout.screen_lazmall))
}

internal fun MainActivity.showMessages() {
    renderProducts(showLayout(R.layout.screen_messages))
}

internal fun MainActivity.renderProducts(root: View) {
    val grid = root.findViewById<GridLayout?>(R.id.product_grid) ?: return
    grid.removeAllViews()
    grid.addView(statusText("Loading products..."))

    store.loadProducts { products ->
        grid.removeAllViews()
        products.forEach { product ->
            grid.addView(productTile(product), productTileParams())
        }
    }
}

internal fun MainActivity.showProductDetail(product: Product) {
    val view = showLayout(
        layoutRes = R.layout.screen_product_detail,
        showBottomNavigation = false,
        title = "Product Details",
        onBack = ::showCurrentShopTab
    )
    var quantity = 1L
    val quantityText = view.findViewById<TextView>(R.id.product_detail_quantity)
    fun renderQuantity() {
        quantityText.text = quantity.toString()
    }

    view.findViewById<TextView>(R.id.product_detail_price).text = product.price
    view.findViewById<View>(R.id.product_detail_quantity_minus).setOnClickListener {
        quantity = (quantity - 1).coerceAtLeast(1)
        renderQuantity()
    }
    view.findViewById<View>(R.id.product_detail_quantity_plus).setOnClickListener {
        val stockLimit = product.stock.takeIf { it > 0 } ?: 99
        quantity = (quantity + 1).coerceAtMost(stockLimit)
        renderQuantity()
    }
    view.findViewById<View>(R.id.product_detail_add_to_cart).setOnClickListener {
        addToCart(product, quantity)
    }
    view.findViewById<View>(R.id.product_detail_buy_now).setOnClickListener {
        addToCart(product, quantity, goToCartAfterAdd = true)
    }

    val detailContainer = view.findViewById<LinearLayout>(R.id.product_detail_container)
    detailContainer.removeAllViews()
    detailContainer.addView(productImage(product), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(260)))
    detailContainer.addView(productDetailCard(product), cardParams())
}

internal fun MainActivity.productTile(product: Product): View {
    val tile = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        elevation = dp(2).toFloat()
        setPadding(0, 0, 0, dp(8))
        setOnClickListener { showProductDetail(product) }
    }

    tile.addView(productImage(product), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(126)))

    tile.addView(TextView(this).apply {
        text = product.title
        setTextColor(Color.rgb(45, 71, 120))
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 2
        setPadding(dp(10), dp(10), dp(10), 0)
    })

    tile.addView(TextView(this).apply {
        text = product.price
        setTextColor(Color.rgb(232, 79, 136))
        textSize = 18f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(10), dp(6), dp(10), 0)
    })

    tile.addView(TextView(this).apply {
        text = product.metaText()
        setTextColor(Color.rgb(132, 136, 148))
        textSize = 12f
        setPadding(dp(10), dp(4), dp(10), 0)
    })

    return tile
}

internal fun MainActivity.productDetailCard(product: Product): View {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(16), dp(16), dp(16))
    }
    card.addView(TextView(this).apply {
        text = product.title
        setTextColor(Color.rgb(26, 28, 36))
        textSize = 22f
        typeface = Typeface.DEFAULT_BOLD
    })
    card.addView(TextView(this).apply {
        text = product.price
        setTextColor(Color.rgb(232, 79, 136))
        textSize = 24f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(10), 0, 0)
    })
    card.addView(TextView(this).apply {
        text = product.metaText()
        setTextColor(Color.rgb(80, 84, 96))
        textSize = 15f
        setPadding(0, dp(8), 0, 0)
    })
    card.addView(detailRow("Category", product.tag))
    card.addView(detailRow("Seller", product.sellerName.ifBlank { product.sellerId.ifBlank { "Lazada PH" } }))
    card.addView(detailRow("Stock", if (product.stock > 0) "${product.stock} available" else "Available"))
    card.addView(detailRow("Delivery Fee", checkoutShippingFee(listOf(CartItem(product))).toPesoText()))
    card.addView(detailRow("ETA", checkoutDeliveryEta()))
    card.addView(detailRow("Variants", product.variants.ifEmpty { listOf("Standard") }.joinToString(", ")))
    card.addView(detailRow("Description", product.description.ifBlank { "Quality checked item with secure delivery and seller-backed fulfillment." }))
    card.addView(detailRow("Reviews", product.reviews.ifEmpty { listOf("No written reviews yet.") }.joinToString("\n")))
    return card
}

internal fun MainActivity.productImage(product: Product): View {
    val frame = FrameLayout(this).apply {
        background = GradientDrawable().apply {
        setColors(intArrayOf(product.accent, Color.rgb(232, 79, 136)))
        setOrientation(GradientDrawable.Orientation.TL_BR)
        cornerRadii = floatArrayOf(
                dp(8).toFloat(), dp(8).toFloat(),
                dp(8).toFloat(), dp(8).toFloat(),
                0f, 0f,
                0f, 0f
            )
        }
    }

    val image = ImageView(this).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        setBackgroundColor(product.accent)
    }
    frame.addView(image, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

    frame.addView(TextView(this).apply {
        text = product.tag
        setTextColor(readableTextColor(product.accent))
        textSize = 15f
        typeface = Typeface.DEFAULT_BOLD
        gravity = android.view.Gravity.BOTTOM or android.view.Gravity.START
        setPadding(dp(10), dp(8), dp(10), dp(10))
    }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

    product.imageUrl?.let { url -> loadImage(url, image) }
    return frame
}

internal fun MainActivity.loadImage(url: String, imageView: ImageView) {
    if (url.startsWith("content://") || url.startsWith("file://")) {
        imageView.setImageURI(android.net.Uri.parse(url))
        return
    }

    Thread {
        val bitmap = runCatching {
            java.net.URL(url).openStream().use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
        if (bitmap != null) {
            runOnUiThread { imageView.setImageBitmap(bitmap) }
        }
    }.start()
}

internal fun MainActivity.productTileParams(): ViewGroup.MarginLayoutParams {
    return ViewGroup.MarginLayoutParams(resources.displayMetrics.widthPixels / 2 - dp(30), dp(238)).apply {
        setMargins(dp(6), dp(6), dp(6), dp(12))
    }
}

internal fun MainActivity.readableTextColor(background: Int): Int {
    val red = Color.red(background)
    val green = Color.green(background)
    val blue = Color.blue(background)
    return if ((red * 299 + green * 587 + blue * 114) / 1000 > 160) Color.rgb(26, 28, 36) else Color.WHITE
}

internal fun MainActivity.addToCart(product: Product, quantity: Long = 1, goToCartAfterAdd: Boolean = false) {
    store.addToCart(product, quantity) { success, error ->
        if (success) {
            val existingIndex = cartItems.indexOfFirst {
                it.product.documentId == product.documentId && product.documentId.isNotBlank()
            }
            if (existingIndex >= 0) {
                val existing = cartItems[existingIndex]
                cartItems[existingIndex] = existing.copy(quantity = existing.quantity + quantity)
            } else {
                cartItems.add(CartItem(product, quantity))
            }
            Toast.makeText(this, "${product.title} added to cart.", Toast.LENGTH_SHORT).show()
            if (goToCartAfterAdd) {
                openCartTab()
            }
        } else {
            Toast.makeText(this, error ?: "Could not add to cart.", Toast.LENGTH_LONG).show()
        }
    }
}
