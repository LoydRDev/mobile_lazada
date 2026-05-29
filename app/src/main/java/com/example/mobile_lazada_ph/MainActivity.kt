package com.example.mobile_lazada_ph

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {
    internal lateinit var store: FirebaseStore
    internal lateinit var container: FrameLayout
    internal lateinit var bottomNav: BottomNavigationView
    internal val cartItems = mutableListOf<CartItem>()
    internal var currentSeller: SellerProfile? = null
    internal var checkoutPaymentMethod = "cash_on_delivery"
    internal var checkoutVoucherCode = ""
    internal var checkoutShippingOption = "standard"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = FirebaseStore(this)
        window.statusBarColor = Color.rgb(232, 79, 136)

        setContentView(R.layout.activity_main)
        container = findViewById(R.id.screen_container)
        bottomNav = findViewById(R.id.bottom_navigation)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showHome()
                R.id.nav_mall -> showMall()
                R.id.nav_messages -> showMessages()
                R.id.nav_cart -> showCart()
                R.id.nav_account -> showAccount()
            }
            true
        }

        showLogin()
    }

    internal fun showCurrentShopTab() {
        when (bottomNav.selectedItemId) {
            R.id.nav_mall -> showMall()
            R.id.nav_messages -> showMessages()
            R.id.nav_cart -> showCart()
            R.id.nav_account -> showAccount()
            else -> showHome()
        }
    }

    internal fun returnToAccount() {
        bottomNav.visibility = View.VISIBLE
        bottomNav.selectedItemId = R.id.nav_account
        showAccount()
    }

    internal fun enterShop() {
        store.loadCart { items ->
            cartItems.clear()
            cartItems.addAll(items)
            bottomNav.visibility = View.VISIBLE
            bottomNav.selectedItemId = R.id.nav_home
            showHome()
        }
    }

    internal fun showLayout(
        layoutRes: Int,
        showBottomNavigation: Boolean = true,
        title: String? = null,
        onBack: (() -> Unit)? = null
    ): View {
        bottomNav.visibility = if (showBottomNavigation) View.VISIBLE else View.GONE
        val view = layoutInflater.inflate(layoutRes, container, false)
        container.removeAllViews()
        container.addView(view)

        title?.let { view.findViewById<TextView?>(R.id.header_title)?.text = it }
        view.findViewById<View?>(R.id.nav_back)?.setOnClickListener {
            onBack?.invoke() ?: returnToAccount()
        }
        return view
    }

    // ── Shared UI helpers ────────────────────────────────────────────────────

    internal fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    internal fun cardBackground(): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), Color.rgb(241, 231, 236))
        }
    }

    internal fun cardParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins(0, 0, 0, dp(12))
        }
    }

    internal fun statusText(message: String): View {
        return TextView(this).apply {
            text = message
            setTextColor(Color.rgb(132, 136, 148))
            textSize = 15f
            setPadding(dp(12), dp(18), dp(12), dp(18))
        }
    }

    internal fun actionButton(label: String, color: Int, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColors(intArrayOf(Color.rgb(242, 138, 75), color))
                setOrientation(GradientDrawable.Orientation.LEFT_RIGHT)
            }
            setOnClickListener { onClick() }
        }
    }

    internal fun sectionCard(title: String, rows: List<Pair<String, String>>): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground()
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        card.addView(TextView(this).apply {
            text = title
            setTextColor(Color.rgb(26, 28, 36))
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
        })
        rows.forEach { (label, value) ->
            card.addView(detailRow(label, value))
        }
        return card
    }

    internal fun detailRow(label: String, value: String): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, 0)
        }
        row.addView(TextView(this).apply {
            text = label
            setTextColor(Color.rgb(132, 136, 148))
            textSize = 15f
        }, LinearLayout.LayoutParams(dp(108), ViewGroup.LayoutParams.WRAP_CONTENT))
        row.addView(TextView(this).apply {
            text = value
            setTextColor(Color.rgb(26, 28, 36))
            textSize = 15f
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    internal fun orderHeader(title: String, status: String): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        row.addView(TextView(this).apply {
            text = title
            setTextColor(Color.rgb(26, 28, 36))
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 2
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(TextView(this).apply {
            text = status
            setTextColor(Color.rgb(232, 79, 136))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = android.view.Gravity.END
        })
        return row
    }

    internal fun orderDetail(textValue: String): View {
        return TextView(this).apply {
            text = textValue
            setTextColor(Color.rgb(80, 84, 96))
            textSize = 15f
            setPadding(0, dp(8), 0, 0)
        }
    }

    internal fun orderTotal(textValue: String): View {
        return TextView(this).apply {
            text = textValue
            setTextColor(Color.rgb(26, 28, 36))
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(10), 0, 0)
        }
    }
}
