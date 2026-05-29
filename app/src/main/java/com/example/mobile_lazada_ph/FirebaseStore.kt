package com.example.mobile_lazada_ph

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.security.MessageDigest

data class CustomerProfile(
    val fullName: String = "Loyd Reyes",
    val lazadaId: String = "9999329914015",
    val phone: String = "09459675312",
    val email: String = "",
    val role: String = "buyer",
    val verified: Boolean = false
)

data class DeliveryAddress(
    val recipient: String = "Loyd Reyes",
    val phone: String = "09459675312",
    val line: String = "BlK 6. Lt.7 San Antonio Village Canduman Mandaue City",
    val city: String = "Cebu,Cebu,Kamagayan (Pob.)",
    val category: String = "HOME",
    val isDefault: Boolean = true
)

data class Product(
    val documentId: String = "",
    val productId: String = "",
    val title: String,
    val price: String,
    val priceValue: Long = 0,
    val tag: String,
    val accent: Int,
    val imageUrl: String? = null,
    val rating: Double = 0.0,
    val sold: Long = 0,
    val originalPrice: Long? = null,
    val discount: Long = 0,
    val stock: Long = 0,
    val sellerId: String = "",
    val sellerName: String = "",
    val description: String = "",
    val variants: List<String> = emptyList(),
    val reviews: List<String> = emptyList()
)

data class SellerProfile(
    val sellerId: String,
    val ownerUserId: String,
    val shopName: String,
    val pickupAddress: String,
    val phone: String
)

data class CartItem(
    val product: Product,
    val quantity: Long = 1
)

data class CheckoutResult(
    val orderId: String,
    val total: Long,
    val paymentMethod: String,
    val paymentStatus: String
)

data class OrderLine(
    val name: String,
    val quantity: Long,
    val price: Long,
    val subtotal: Long
)

data class SellerOrder(
    val orderId: String,
    val sellerId: String,
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val items: List<OrderLine>,
    val itemCount: Long,
    val subtotal: Long,
    val paymentMethod: String,
    val paymentStatus: String,
    val payoutStatus: String,
    val cancellationStatus: String,
    val returnStatus: String,
    val status: String,
    val actionRequired: Boolean
)

data class BuyerOrder(
    val orderId: String,
    val sellerStatuses: Map<String, String>,
    val address: String,
    val items: List<OrderLine>,
    val subtotal: Long,
    val discount: Long,
    val voucherCode: String,
    val shippingFee: Long,
    val deliveryEta: String,
    val total: Long,
    val status: String,
    val paymentMethod: String,
    val paymentStatus: String,
    val cancellationStatus: String,
    val returnStatus: String
)

data class SellerProductForm(
    val name: String,
    val price: Long,
    val stock: Long,
    val tag: String,
    val description: String = "",
    val variants: List<String> = emptyList()
)

class FirebaseStore(context: Context) {
    private val app = runCatching { FirebaseApp.initializeApp(context) }.getOrNull()
    private val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    private val firestore = runCatching { FirebaseFirestore.getInstance() }.getOrNull()

    var profile = CustomerProfile()
        private set
    var address = DeliveryAddress()
        private set
    val sampleProducts = listOf(
        Product(title = "PRO COMBAT Running Shorts", price = "P161.10", priceValue = 161, tag = "TOP ITEM", accent = 0xff222831.toInt(), rating = 4.8, sold = 570, stock = 24, sellerName = "Lazada Sports", description = "Lightweight quick-dry shorts for training, running, and daily workouts.", variants = listOf("Black", "Navy", "Large"), reviews = listOf("Breathable fabric and good fit.", "Great value for gym use.")),
        Product(title = "Sinocare Safe-Accu Glucose Monitor", price = "P599.00", priceValue = 599, tag = "LazMall", accent = 0xffc62828.toInt(), rating = 4.7, sold = 1200, stock = 18, sellerName = "Sinocare Official", description = "Home glucose monitoring kit with fast reading and compact storage case.", variants = listOf("Standard Kit", "With 25 Strips", "With 50 Strips"), reviews = listOf("Easy to use and readings are quick.", "Packaging arrived secured.")),
        Product(title = "Outdoor camping alloy keychain backpack", price = "P143.10", priceValue = 143, tag = "Daily", accent = 0xff37474f.toInt(), rating = 4.9, sold = 189, stock = 40, sellerName = "Trail Goods PH", description = "Compact alloy accessory clip for bags, camping gear, and everyday carry.", variants = listOf("Black", "Silver", "Red"), reviews = listOf("Small but sturdy.", "Works well on my backpack.")),
        Product(title = "Basketball Team Shorts", price = "P49.00", priceValue = 49, tag = "Coins save", accent = 0xffeceff1.toInt(), rating = 4.6, sold = 1700, stock = 65, sellerName = "Hoop Basics", description = "Budget-friendly breathable basketball shorts for casual play.", variants = listOf("Small", "Medium", "Large"), reviews = listOf("Good for the price.", "Light material.")),
        Product(title = "Herschel Backpack", price = "P2,673.00", priceValue = 2673, tag = "-40%", accent = 0xff795548.toInt(), rating = 4.9, sold = 2300, stock = 8, sellerName = "Urban Bags", description = "Classic daily backpack with roomy compartments and clean everyday styling.", variants = listOf("Black", "Ash Rose", "Navy"), reviews = listOf("Looks premium and spacious.", "Comfortable straps.")),
        Product(title = "Dikaixi Official Coat", price = "P348.97", priceValue = 348, tag = "-55%", accent = 0xffcfd8dc.toInt(), rating = 4.5, sold = 430, stock = 12, sellerName = "Dikaixi Apparel", description = "Casual lightweight coat for layering in cool weather.", variants = listOf("Gray", "Khaki", "XL"), reviews = listOf("Nice fit for casual wear.", "Color matches the listing."))
    )

    fun signInOrCreate(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        if (app == null || auth == null) {
            onResult(false, "Firebase is not configured.")
            return
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { loadUserProfile(email) { onResult(true, null) } }
            .addOnFailureListener {
                signInWithWebUser(email, password) { webUserFound ->
                    if (webUserFound) {
                        onResult(true, null)
                    } else {
                        onResult(false, "Invalid email or password.")
                    }
                }
            }
    }

    fun registerBuyer(form: RegistrationForm, onResult: (Boolean, String?) -> Unit) {
        if (app == null || firestore == null) {
            onResult(false, "Firebase is not configured.")
            return
        }

        val firebaseAuth = auth
        if (firebaseAuth == null) {
            saveBuyerProfile(form, "u_${System.currentTimeMillis()}", onResult)
            return
        }

        firebaseAuth.createUserWithEmailAndPassword(form.email, form.password)
            .addOnSuccessListener { result ->
                val userId = result.user?.uid ?: "u_${System.currentTimeMillis()}"
                saveBuyerProfile(form, userId, onResult)
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Registration failed", error)
                if (error is FirebaseAuthUserCollisionException) {
                    onResult(false, "An account with this email already exists.")
                } else {
                    saveBuyerProfile(form, "u_${System.currentTimeMillis()}", onResult)
                }
            }
    }

    private fun saveBuyerProfile(form: RegistrationForm, userId: String, onResult: (Boolean, String?) -> Unit) {
        saveUserProfile(
            userId = userId,
            fullName = form.fullName,
            email = form.email,
            phone = form.phone,
            password = form.password,
            onResult = onResult
        )
    }

    private fun signInWithWebUser(email: String, password: String, onResult: (Boolean) -> Unit) {
        if (firestore == null) {
            onResult(false)
            return
        }

        firestore.collection(USERS_COLLECTION)
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                val document = snapshot.documents.firstOrNull()
                if (document == null || !document.passwordMatches(email, password)) {
                    onResult(false)
                    return@addOnSuccessListener
                }

                profile = CustomerProfile(
                    fullName = document.getString("name") ?: profile.fullName,
                    lazadaId = document.get("id")?.toString() ?: document.id,
                    phone = document.getString("phone") ?: "",
                    email = document.getString("email") ?: email,
                    role = document.getString("role") ?: "buyer",
                    verified = document.getBoolean("verified") ?: false
                )
                onResult(true)
            }
            .addOnFailureListener {
                Log.w(TAG, "Web user lookup failed", it)
                onResult(false)
            }
    }

    private fun createFirebaseAndWebUser(
        email: String,
        password: String,
        signInError: Exception,
        onResult: (Boolean, String?) -> Unit
    ) {
        auth?.createUserWithEmailAndPassword(email, password)
            ?.addOnSuccessListener { result ->
                val userId = result.user?.uid ?: "u_${System.currentTimeMillis()}"
                saveUserProfile(
                    userId = userId,
                    fullName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                    email = email,
                    phone = "",
                    password = password,
                    onResult = onResult
                )
            }
            ?.addOnFailureListener { createError ->
                Log.w(TAG, "Firebase auth failed", createError)
                saveUserProfile(
                    userId = "u_${System.currentTimeMillis()}",
                    fullName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                    email = email,
                    phone = "",
                    password = password,
                    onResult = onResult
                )
            }
            ?: onResult(false, signInError.localizedMessage)
    }

    private fun saveUserProfile(
        userId: String,
        fullName: String,
        email: String,
        phone: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val db = firestore
        if (db == null) {
            onResult(false, "Firestore is not configured.")
            return
        }

        profile = CustomerProfile(
            fullName = fullName,
            lazadaId = userId,
            phone = phone,
            email = email,
            role = "buyer",
            verified = false
        )
        db.collection(USERS_COLLECTION).document(userId).set(
            mapOf(
                "__storeIndex" to System.currentTimeMillis(),
                "email" to email,
                "id" to userId,
                "name" to fullName,
                "passwordHash" to passwordHash(email, password),
                "authProvider" to "firebase_or_firestore_fallback",
                "phone" to phone,
                "role" to "buyer",
                "verified" to false
            ),
            SetOptions.merge()
        ).addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "User profile save failed", error)
            onResult(false, error.localizedMessage ?: "Registration profile failed.")
        }
    }

    private fun loadUserProfile(email: String, onComplete: () -> Unit) {
        if (firestore == null) {
            onComplete()
            return
        }

        firestore.collection(USERS_COLLECTION)
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                val document = snapshot.documents.firstOrNull()
                if (document != null) {
                    profile = CustomerProfile(
                        fullName = document.getString("name") ?: profile.fullName,
                        lazadaId = document.get("id")?.toString() ?: document.id,
                        phone = document.getString("phone") ?: "",
                        email = document.getString("email") ?: email,
                        role = document.getString("role") ?: "buyer",
                        verified = document.getBoolean("verified") ?: false
                    )
                }
                onComplete()
            }
            .addOnFailureListener {
                Log.w(TAG, "Profile load failed", it)
                onComplete()
            }
    }

    fun loadProducts(onResult: (List<Product>) -> Unit) {
        if (app == null || firestore == null) {
            onResult(sampleProducts)
            return
        }

        loadProductsFrom(PRODUCTS_COLLECTION) { products ->
            if (products.isNotEmpty()) {
                onResult(products)
            } else {
                loadProductsFrom("products") { fallbackProducts ->
                    onResult(fallbackProducts.ifEmpty { sampleProducts })
                }
            }
        }
    }

    private fun loadProductsFrom(collection: String, onResult: (List<Product>) -> Unit) {
        val db = firestore
        if (db == null) {
            onResult(emptyList())
            return
        }

        db.collection(collection)
            .get()
            .addOnSuccessListener { snapshot ->
                val products = snapshot.documents.mapNotNull { document -> productFromMap(document.id, document.data) }
                onResult(products)
            }
            .addOnFailureListener {
                Log.w(TAG, "Product load failed", it)
                onResult(emptyList())
            }
    }

    fun signInAnonymously() {
        if (app == null || auth == null || auth.currentUser != null) return
        auth.signInAnonymously().addOnFailureListener {
            Log.w(TAG, "Anonymous sign-in failed", it)
        }
    }

    fun saveAddress(address: DeliveryAddress) {
        this.address = address
        if (app == null || firestore == null) {
            Log.i(TAG, "Firebase is not configured yet. Address kept as local demo data.")
            return
        }
        firestore.collection("addresses")
            .document(address.phone)
            .set(address)
            .addOnFailureListener { Log.w(TAG, "Address save failed", it) }
    }

    fun updateCustomerProfile(
        fullName: String,
        phone: String,
        email: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val previousProfile = profile
        val updatedProfile = previousProfile.copy(
            fullName = fullName,
            phone = phone,
            email = email
        )
        profile = updatedProfile

        val db = firestore
        val userId = updatedProfile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(true, null)
            return
        }

        db.collection(USERS_COLLECTION).document(userId).set(
            mapOf(
                "name" to fullName,
                "phone" to phone,
                "email" to email,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            profile = previousProfile
            Log.w(TAG, "Profile update failed", error)
            onResult(false, error.localizedMessage ?: "Profile update failed.")
        }
    }

    fun loadSellerProfile(onResult: (SellerProfile?, String?) -> Unit) {
        val db = firestore
        val userId = profile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(null, "Firestore is not configured.")
            return
        }

        db.collection(SELLERS_COLLECTION)
            .document(userId.toSellerId())
            .get()
            .addOnSuccessListener { document ->
                onResult(document.toSellerProfile(), null)
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Seller profile load failed", error)
                onResult(null, error.localizedMessage ?: "Seller profile load failed.")
            }
    }

    fun registerSeller(shopName: String, pickupAddress: String, phone: String, onResult: (Boolean, SellerProfile?, String?) -> Unit) {
        val db = firestore
        val userId = profile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(false, null, "Firestore is not configured.")
            return
        }

        val sellerId = userId.toSellerId()
        val seller = SellerProfile(
            sellerId = sellerId,
            ownerUserId = userId,
            shopName = shopName,
            pickupAddress = pickupAddress,
            phone = phone
        )
        val sellerMap = mapOf(
            "id" to seller.sellerId,
            "sellerId" to seller.sellerId,
            "ownerUserId" to seller.ownerUserId,
            "shopName" to seller.shopName,
            "pickupAddress" to seller.pickupAddress,
            "phone" to seller.phone,
            "status" to "active",
            "updatedAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp(),
            "__storeIndex" to System.currentTimeMillis()
        )

        db.runBatch { batch ->
            batch.set(db.collection(SELLERS_COLLECTION).document(sellerId), sellerMap, SetOptions.merge())
            batch.set(
                db.collection(USERS_COLLECTION).document(userId),
                mapOf("sellerId" to sellerId, "role" to "seller", "updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge()
            )
        }.addOnSuccessListener {
            onResult(true, seller, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Seller registration failed", error)
            onResult(false, null, error.localizedMessage ?: "Seller registration failed.")
        }
    }

    fun loadSellerProducts(sellerId: String, onResult: (List<Product>, String?) -> Unit) {
        val db = firestore
        if (db == null || sellerId.isBlank()) {
            onResult(emptyList(), "Firestore is not configured.")
            return
        }

        db.collection(PRODUCTS_COLLECTION)
            .whereEqualTo("sellerId", sellerId)
            .get()
            .addOnSuccessListener { snapshot ->
                val products = snapshot.documents
                    .mapNotNull { document -> productFromMap(document.id, document.data) }
                    .sortedBy { it.title.lowercase() }
                onResult(products, null)
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Seller products load failed", error)
                onResult(emptyList(), error.localizedMessage ?: "Seller products load failed.")
            }
    }

    fun saveSellerProduct(sellerId: String, form: SellerProductForm, onResult: (Boolean, String?) -> Unit) {
        val db = firestore
        if (db == null || sellerId.isBlank()) {
            onResult(false, "Firestore is not configured.")
            return
        }

        val productId = "p_${System.currentTimeMillis()}"
        db.collection(PRODUCTS_COLLECTION).document(productId).set(
            mapOf(
                "id" to productId,
                "productId" to productId,
                "sellerId" to sellerId,
                "name" to form.name,
                "title" to form.name,
                "price" to form.price,
                "stock" to form.stock,
                "tag" to form.tag.ifBlank { "Seller" },
                "category" to form.tag.ifBlank { "Seller" },
                "sellerName" to sellerId,
                "description" to form.description,
                "variants" to form.variants,
                "reviews" to emptyList<String>(),
                "rating" to 0.0,
                "sold" to 0,
                "accentColor" to "#F5F5F5",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "__storeIndex" to System.currentTimeMillis()
            )
        ).addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Seller product save failed", error)
            onResult(false, error.localizedMessage ?: "Seller product save failed.")
        }
    }

    fun updateSellerProductStock(productDocId: String, stock: Long, onResult: (Boolean, String?) -> Unit) {
        val db = firestore
        if (db == null || productDocId.isBlank()) {
            onResult(false, "Firestore is not configured.")
            return
        }

        db.collection(PRODUCTS_COLLECTION).document(productDocId).update(
            mapOf(
                "stock" to stock.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Seller product stock update failed", error)
            onResult(false, error.localizedMessage ?: "Stock update failed.")
        }
    }

    fun loadCart(onResult: (List<CartItem>) -> Unit) {
        val db = firestore
        val userId = profile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(emptyList())
            return
        }

        db.collection(CARTS_COLLECTION)
            .document(userId)
            .collection(CART_ITEMS_COLLECTION)
            .get()
            .addOnSuccessListener { snapshot ->
                val items = snapshot.documents.mapNotNull { document ->
                    val product = productFromMap(document.id, document.data) ?: return@mapNotNull null
                    CartItem(product, document.getLong("quantity") ?: 1)
                }
                onResult(items)
            }
            .addOnFailureListener {
                Log.w(TAG, "Cart load failed", it)
                onResult(emptyList())
            }
    }

    fun addToCart(product: Product, quantity: Long = 1, onResult: (Boolean, String?) -> Unit) {
        val db = firestore
        val userId = profile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(false, "Firestore is not configured.")
            return
        }
        if (product.documentId.isBlank()) {
            onResult(false, "Sample products cannot be persisted to cart.")
            return
        }

        val itemRef = db.collection(CARTS_COLLECTION)
            .document(userId)
            .collection(CART_ITEMS_COLLECTION)
            .document(product.documentId)
        val cartRef = db.collection(CARTS_COLLECTION).document(userId)

        db.runBatch { batch ->
            batch.set(cartRef, mapOf("userId" to userId, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())
            batch.set(
                itemRef,
                product.toCartMap() + mapOf(
                    "quantity" to FieldValue.increment(quantity),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
        }.addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Add to cart failed", error)
            onResult(false, error.localizedMessage ?: "Add to cart failed.")
        }
    }

    fun updateCartQuantity(productDocId: String, quantity: Long, onResult: (Boolean, String?) -> Unit) {
        val db = firestore
        val userId = profile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(false, "Firestore is not configured.")
            return
        }
        val itemRef = db.collection(CARTS_COLLECTION)
            .document(userId)
            .collection(CART_ITEMS_COLLECTION)
            .document(productDocId)

        if (quantity <= 0) {
            itemRef.delete()
                .addOnSuccessListener { onResult(true, null) }
                .addOnFailureListener { error -> onResult(false, error.localizedMessage ?: "Remove failed.") }
            return
        }

        itemRef.update(
            mapOf(
                "quantity" to quantity,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Cart quantity update failed", error)
            onResult(false, error.localizedMessage ?: "Quantity update failed.")
        }
    }

    fun removeFromCart(productDocId: String, onResult: (Boolean, String?) -> Unit) {
        updateCartQuantity(productDocId, 0, onResult)
    }

    fun clearCart(onResult: (Boolean) -> Unit = {}) {
        val db = firestore
        val userId = profile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(false)
            return
        }

        db.collection(CARTS_COLLECTION)
            .document(userId)
            .collection(CART_ITEMS_COLLECTION)
            .get()
            .addOnSuccessListener { snapshot ->
                val batch = db.batch()
                snapshot.documents.forEach { batch.delete(it.reference) }
                batch.set(
                    db.collection(CARTS_COLLECTION).document(userId),
                    mapOf("updatedAt" to FieldValue.serverTimestamp()),
                    SetOptions.merge()
                )
                batch.commit()
                    .addOnSuccessListener { onResult(true) }
                    .addOnFailureListener {
                        Log.w(TAG, "Cart clear failed", it)
                        onResult(false)
                    }
            }
            .addOnFailureListener {
                Log.w(TAG, "Cart clear load failed", it)
                onResult(false)
            }
    }

    fun checkout(
        items: List<CartItem>,
        shippingAddress: DeliveryAddress = address,
        paymentMethod: String = "cash_on_delivery",
        shippingFee: Long = 0,
        voucherCode: String = "",
        discount: Long = 0,
        deliveryEta: String = "2-5 days after seller accepts",
        onResult: (Boolean, CheckoutResult?, String?) -> Unit
    ) {
        val db = firestore
        if (db == null) {
            onResult(false, null, "Firestore is not configured.")
            return
        }
        if (items.isEmpty()) {
            onResult(false, null, "Your cart is empty.")
            return
        }
        val invalidItem = items.firstOrNull { it.product.documentId.isBlank() }
        if (invalidItem != null) {
            onResult(false, null, "Sample products cannot be checked out. Add products from Firestore first.")
            return
        }

        val orderId = "o_${System.currentTimeMillis()}"
        val subtotal = items.sumOf { it.product.priceValue * it.quantity }
        val total = (subtotal + shippingFee - discount).coerceAtLeast(0)
        val paymentStatus = if (paymentMethod == "cash_on_delivery") "unpaid" else "paid"
        val orderRef = db.collection(ORDERS_COLLECTION).document(orderId)
        val sellerGroups = items.groupBy { it.product.sellerId.ifBlank { "unassigned_seller" } }
        val sellerIds = sellerGroups.keys.toList()

        db.runTransaction { transaction ->
            val productRefs = items.map { item ->
                item to db.collection(PRODUCTS_COLLECTION).document(item.product.documentId)
            }

            productRefs.forEach { (item, productRef) ->
                val snapshot = transaction.get(productRef)
                val stock = snapshot.getLong("stock") ?: 0
                if (stock < item.quantity) {
                    throw IllegalStateException("${item.product.title} only has $stock left in stock.")
                }
            }

            productRefs.forEach { (item, productRef) ->
                transaction.update(productRef, "stock", FieldValue.increment(-item.quantity))
                transaction.update(productRef, "sold", FieldValue.increment(item.quantity))
            }

            transaction.set(
                orderRef,
                mapOf(
                    "id" to orderId,
                    "buyerId" to profile.lazadaId,
                    "userId" to profile.lazadaId,
                    "sellerIds" to sellerIds,
                    "sellerCount" to sellerIds.size,
                    "sellerStatuses" to sellerIds.associateWith { "pending_acceptance" },
                    "fulfillmentStatus" to "awaiting_seller_acceptance",
                    "customerName" to profile.fullName,
                    "customerEmail" to profile.email,
                    "customerPhone" to profile.phone,
                    "items" to items.map { item ->
                        mapOf(
                            "productId" to item.product.productId,
                            "productDocId" to item.product.documentId,
                            "sellerId" to item.product.sellerId,
                            "name" to item.product.title,
                            "image" to item.product.imageUrl,
                            "price" to item.product.priceValue,
                            "quantity" to item.quantity,
                            "subtotal" to item.product.priceValue * item.quantity
                        )
                    },
                    "subtotal" to subtotal,
                    "discount" to discount,
                    "voucherCode" to voucherCode,
                    "shippingFee" to shippingFee,
                    "deliveryEta" to deliveryEta,
                    "total" to total,
                    "status" to "pending_seller_acceptance",
                    "cancellationStatus" to "none",
                    "returnStatus" to "none",
                    "paymentStatus" to paymentStatus,
                    "paymentMethod" to paymentMethod,
                    "shippingAddress" to mapOf(
                        "recipient" to shippingAddress.recipient,
                        "phone" to shippingAddress.phone,
                        "line" to shippingAddress.line,
                        "city" to shippingAddress.city,
                        "category" to shippingAddress.category
                    ),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "__storeIndex" to System.currentTimeMillis()
                )
            )

            sellerGroups.forEach { (sellerId, sellerItems) ->
                val sellerSubtotal = sellerItems.sumOf { it.product.priceValue * it.quantity }
                val sellerOrder = mapOf(
                    "id" to "${sellerId}_$orderId",
                    "orderId" to orderId,
                    "sellerId" to sellerId,
                    "buyerId" to profile.lazadaId,
                    "customerName" to profile.fullName,
                    "customerEmail" to profile.email,
                    "customerPhone" to profile.phone,
                    "items" to sellerItems.map { item ->
                        mapOf(
                            "productId" to item.product.productId,
                            "productDocId" to item.product.documentId,
                            "name" to item.product.title,
                            "image" to item.product.imageUrl,
                            "price" to item.product.priceValue,
                            "quantity" to item.quantity,
                            "subtotal" to item.product.priceValue * item.quantity
                        )
                    },
                    "itemCount" to sellerItems.sumOf { it.quantity },
                    "subtotal" to sellerSubtotal,
                    "status" to "pending_acceptance",
                    "sellerActionRequired" to true,
                    "payoutStatus" to "pending_delivery",
                    "cancellationStatus" to "none",
                    "returnStatus" to "none",
                    "paymentStatus" to paymentStatus,
                    "paymentMethod" to paymentMethod,
                    "shippingAddress" to mapOf(
                        "recipient" to shippingAddress.recipient,
                        "phone" to shippingAddress.phone,
                        "line" to shippingAddress.line,
                        "city" to shippingAddress.city,
                        "category" to shippingAddress.category
                    ),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "__storeIndex" to System.currentTimeMillis()
                )
                transaction.set(db.collection(SELLER_ORDERS_COLLECTION).document("${sellerId}_$orderId"), sellerOrder)
                transaction.set(
                    db.collection(SELLERS_COLLECTION).document(sellerId).collection(SELLER_ORDER_SUBCOLLECTION).document(orderId),
                    sellerOrder
                )
            }
            CheckoutResult(orderId, total, paymentMethod, paymentStatus)
        }.addOnSuccessListener { result ->
            onResult(true, result, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Checkout transaction failed", error)
            onResult(false, null, error.localizedMessage ?: "Checkout failed.")
        }
    }

    fun loadSellerOrders(sellerId: String = profile.lazadaId, onResult: (List<SellerOrder>, String?) -> Unit) {
        val db = firestore
        if (db == null) {
            onResult(emptyList(), "Firestore is not configured.")
            return
        }
        if (sellerId.isBlank()) {
            onResult(emptyList(), "Seller account is not available.")
            return
        }

        db.collection(SELLER_ORDERS_COLLECTION)
            .whereEqualTo("sellerId", sellerId)
            .get()
            .addOnSuccessListener { snapshot ->
                val orders = snapshot.documents
                    .mapNotNull { it.toSellerOrder() }
                    .sortedByDescending { it.orderId }
                onResult(orders, null)
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Seller orders load failed", error)
                onResult(emptyList(), error.localizedMessage ?: "Seller orders load failed.")
            }
    }

    fun loadBuyerOrders(onResult: (List<BuyerOrder>, String?) -> Unit) {
        val db = firestore
        val userId = profile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(emptyList(), "Firestore is not configured.")
            return
        }

        db.collection(ORDERS_COLLECTION)
            .whereEqualTo("buyerId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val orders = snapshot.documents
                    .mapNotNull { it.toBuyerOrder() }
                    .sortedByDescending { it.orderId }
                onResult(orders, null)
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Buyer orders load failed", error)
                onResult(emptyList(), error.localizedMessage ?: "Buyer orders load failed.")
            }
    }

    fun updateSellerOrderStatus(
        sellerId: String,
        orderId: String,
        status: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val db = firestore
        if (db == null) {
            onResult(false, "Firestore is not configured.")
            return
        }

        val sellerOrderId = "${sellerId}_$orderId"
        val sellerUpdates = mutableMapOf<String, Any>(
            "status" to status,
            "sellerActionRequired" to false,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (status == "rejected" || status == "cancelled") {
            sellerUpdates["cancellationStatus"] = "cancelled"
            sellerUpdates["payoutStatus"] = "cancelled"
        }
        if (status == "delivered") {
            sellerUpdates["payoutStatus"] = "ready_for_payout"
        }
        if (status == "return_requested") {
            sellerUpdates["returnStatus"] = "requested"
            sellerUpdates["payoutStatus"] = "on_hold"
        }
        if (status == "refunded") {
            sellerUpdates["returnStatus"] = "refunded"
            sellerUpdates["paymentStatus"] = "refunded"
            sellerUpdates["payoutStatus"] = "refunded"
        }

        db.runTransaction { transaction ->
            val orderRef = db.collection(ORDERS_COLLECTION).document(orderId)
            val orderSnapshot = transaction.get(orderRef)
            val currentStatuses = (orderSnapshot.get("sellerStatuses") as? Map<*, *>)
                ?.mapNotNull { (key, value) ->
                    val currentSellerId = key as? String ?: return@mapNotNull null
                    currentSellerId to value.toString()
                }
                ?.toMap()
                ?: emptyMap()
            val nextStatuses = currentStatuses + (sellerId to status)
            val buyerStatus = nextStatuses.toBuyerVisibleOrderStatus()

            transaction.update(db.collection(SELLER_ORDERS_COLLECTION).document(sellerOrderId), sellerUpdates)
            transaction.update(
                db.collection(SELLERS_COLLECTION).document(sellerId).collection(SELLER_ORDER_SUBCOLLECTION).document(orderId),
                sellerUpdates
            )
            transaction.update(
                orderRef,
                mutableMapOf<String, Any>(
                    "sellerStatuses.$sellerId" to status,
                    "status" to buyerStatus,
                    "fulfillmentStatus" to buyerStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).apply {
                    if (buyerStatus == "seller_rejected" || buyerStatus == "cancelled") {
                        put("cancellationStatus", "cancelled")
                    }
                    if (buyerStatus == "return_requested") {
                        put("returnStatus", "requested")
                    }
                    if (buyerStatus == "refunded") {
                        put("returnStatus", "refunded")
                        put("paymentStatus", "refunded")
                    }
                }
            )
            buyerStatus
        }.addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Seller order status update failed", error)
            onResult(false, error.localizedMessage ?: "Seller status update failed.")
        }
    }

    fun updateBuyerOrderStatus(order: BuyerOrder, status: String, onResult: (Boolean, String?) -> Unit) {
        val db = firestore
        if (db == null) {
            onResult(false, "Firestore is not configured.")
            return
        }

        val sellerStatuses = order.sellerStatuses.keys.associateWith { status }
        val orderUpdates = mutableMapOf<String, Any>(
            "sellerStatuses" to sellerStatuses,
            "status" to status,
            "fulfillmentStatus" to status,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val sellerUpdates = mutableMapOf<String, Any>(
            "status" to status,
            "sellerActionRequired" to false,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        when (status) {
            "cancelled" -> {
                orderUpdates["cancellationStatus"] = "cancelled"
                sellerUpdates["cancellationStatus"] = "cancelled"
                sellerUpdates["payoutStatus"] = "cancelled"
            }
            "return_requested" -> {
                orderUpdates["returnStatus"] = "requested"
                sellerUpdates["returnStatus"] = "requested"
                sellerUpdates["payoutStatus"] = "on_hold"
            }
            "refunded" -> {
                orderUpdates["returnStatus"] = "refunded"
                orderUpdates["paymentStatus"] = "refunded"
                sellerUpdates["returnStatus"] = "refunded"
                sellerUpdates["paymentStatus"] = "refunded"
                sellerUpdates["payoutStatus"] = "refunded"
            }
        }

        db.runBatch { batch ->
            batch.update(db.collection(ORDERS_COLLECTION).document(order.orderId), orderUpdates)
            order.sellerStatuses.keys.forEach { sellerId ->
                val sellerOrderId = "${sellerId}_${order.orderId}"
                batch.update(db.collection(SELLER_ORDERS_COLLECTION).document(sellerOrderId), sellerUpdates)
                batch.update(
                    db.collection(SELLERS_COLLECTION).document(sellerId).collection(SELLER_ORDER_SUBCOLLECTION).document(order.orderId),
                    sellerUpdates
                )
            }
        }.addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Buyer order status update failed", error)
            onResult(false, error.localizedMessage ?: "Order update failed.")
        }
    }

    companion object {
        private const val TAG = "FirebaseStore"
        private const val USERS_COLLECTION = "lazada_ph_users"
        private const val SELLERS_COLLECTION = "lazada_ph_sellers"
        private const val PRODUCTS_COLLECTION = "lazada_ph_products"
        private const val ORDERS_COLLECTION = "lazada_ph_orders"
        private const val SELLER_ORDERS_COLLECTION = "lazada_ph_seller_orders"
        private const val SELLER_ORDER_SUBCOLLECTION = "orders"
        private const val CARTS_COLLECTION = "lazada_ph_carts"
        private const val CART_ITEMS_COLLECTION = "items"
    }
}

private fun productFromMap(documentId: String, data: Map<String, Any?>?): Product? {
    if (data == null) return null
    val title = data["name"] as? String
        ?: data["title"] as? String
        ?: return null
    val priceValue = data["price"].toLongPrice()
    val discount = data["discount"].toLongPrice()
    val brand = data["brand"] as? String
    val category = data["category"] as? String
    val tag = when {
        discount > 0 -> "-$discount%"
        !brand.isNullOrBlank() -> brand
        !category.isNullOrBlank() -> category
        else -> data["tag"] as? String ?: "LazMall"
    }

    return Product(
        documentId = (data["productDocId"] as? String)?.ifBlank { documentId } ?: documentId,
        productId = data["id"] as? String ?: data["productId"] as? String ?: documentId,
        title = title,
        price = priceValue.toPesoPrice(),
        priceValue = priceValue,
        tag = tag,
        accent = (data["accentColor"] as? String).toColorOrDefault(),
        imageUrl = data["image"] as? String,
        rating = (data["rating"] as? Number)?.toDouble() ?: 0.0,
        sold = data["sold"].toLongPrice(),
        originalPrice = (data["originalPrice"] as? Number)?.toLong(),
        discount = discount,
        stock = data["stock"].toLongPrice(),
        sellerId = data["sellerId"] as? String ?: "",
        sellerName = data["sellerName"] as? String ?: data["shopName"] as? String ?: data["brand"] as? String ?: "",
        description = data["description"] as? String ?: data["details"] as? String ?: "",
        variants = data["variants"].toStringList(),
        reviews = data["reviews"].toStringList()
    )
}

private fun DocumentSnapshot.toSellerProfile(): SellerProfile? {
    if (!exists()) return null
    return SellerProfile(
        sellerId = getString("sellerId") ?: getString("id") ?: id,
        ownerUserId = getString("ownerUserId") ?: "",
        shopName = getString("shopName") ?: "Seller Shop",
        pickupAddress = getString("pickupAddress") ?: "",
        phone = getString("phone") ?: ""
    )
}

private fun DocumentSnapshot.toSellerOrder(): SellerOrder? {
    val orderId = getString("orderId") ?: return null
    val shippingAddress = get("shippingAddress") as? Map<*, *>
    return SellerOrder(
        orderId = orderId,
        sellerId = getString("sellerId") ?: "",
        customerName = getString("customerName") ?: "Customer",
        customerPhone = getString("customerPhone") ?: "",
        address = shippingAddress.addressText(),
        items = orderLines(get("items")),
        itemCount = getLong("itemCount") ?: 0,
        subtotal = get("subtotal").toLongPrice(),
        paymentMethod = getString("paymentMethod") ?: "cash_on_delivery",
        paymentStatus = getString("paymentStatus") ?: "unpaid",
        payoutStatus = getString("payoutStatus") ?: "pending_delivery",
        cancellationStatus = getString("cancellationStatus") ?: "none",
        returnStatus = getString("returnStatus") ?: "none",
        status = getString("status") ?: "pending_acceptance",
        actionRequired = getBoolean("sellerActionRequired") ?: false
    )
}

private fun DocumentSnapshot.toBuyerOrder(): BuyerOrder? {
    val orderId = getString("id") ?: getString("orderId") ?: id
    val shippingAddress = get("shippingAddress") as? Map<*, *>
    val sellerStatuses = (get("sellerStatuses") as? Map<*, *>)
        ?.mapNotNull { (key, value) ->
            val sellerId = key as? String ?: return@mapNotNull null
            sellerId to value.toString()
        }
        ?.toMap()
        ?: emptyMap()
    return BuyerOrder(
        orderId = orderId,
        sellerStatuses = sellerStatuses,
        address = shippingAddress.addressText(),
        items = orderLines(get("items")),
        subtotal = get("subtotal").toLongPrice(),
        discount = get("discount").toLongPrice(),
        voucherCode = getString("voucherCode") ?: "",
        shippingFee = get("shippingFee").toLongPrice(),
        deliveryEta = getString("deliveryEta") ?: "2-5 days after seller accepts",
        total = get("total").toLongPrice(),
        status = getString("status") ?: "pending_seller_acceptance",
        paymentMethod = getString("paymentMethod") ?: "cash_on_delivery",
        paymentStatus = getString("paymentStatus") ?: "unpaid",
        cancellationStatus = getString("cancellationStatus") ?: "none",
        returnStatus = getString("returnStatus") ?: "none"
    )
}

private fun DocumentSnapshot.passwordMatches(email: String, password: String): Boolean {
    val storedHash = getString("passwordHash")
    if (!storedHash.isNullOrBlank()) {
        return storedHash == passwordHash(email, password)
    }
    return getString("password") == password
}

private fun passwordHash(email: String, password: String): String {
    val bytes = MessageDigest.getInstance("SHA-256")
        .digest("${email.lowercase()}:$password".toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}

private fun Any?.toStringList(): List<String> {
    return when (this) {
        is List<*> -> mapNotNull { it?.toString()?.takeIf { value -> value.isNotBlank() } }
        is String -> split("|", ",").map { it.trim() }.filter { it.isNotBlank() }
        else -> emptyList()
    }
}

private fun orderLines(rawItems: Any?): List<OrderLine> {
    val items = rawItems as? List<*> ?: return emptyList()
    return items.mapNotNull { raw ->
        val item = raw as? Map<*, *> ?: return@mapNotNull null
        val name = item["name"] as? String ?: return@mapNotNull null
        OrderLine(
            name = name,
            quantity = item["quantity"].toLongPrice(),
            price = item["price"].toLongPrice(),
            subtotal = item["subtotal"].toLongPrice()
        )
    }
}

private fun Map<*, *>?.addressText(): String {
    if (this == null) return ""
    return listOfNotNull(
        this["recipient"] as? String,
        this["line"] as? String,
        this["city"] as? String
    ).filter { it.isNotBlank() }.joinToString(", ")
}

private fun Product.toCartMap(): Map<String, Any?> {
    return mapOf(
        "productDocId" to documentId,
        "productId" to productId,
        "sellerId" to sellerId,
        "name" to title,
        "title" to title,
        "image" to imageUrl,
        "price" to priceValue,
        "tag" to tag,
        "accentColor" to "#%06X".format(0xFFFFFF and accent),
        "rating" to rating,
        "sold" to sold,
        "originalPrice" to originalPrice,
        "discount" to discount,
        "stock" to stock,
        "sellerName" to sellerName,
        "description" to description,
        "variants" to variants,
        "reviews" to reviews,
        "createdAt" to FieldValue.serverTimestamp(),
        "__storeIndex" to System.currentTimeMillis()
    )
}

private fun String?.toColorOrDefault(): Int {
    if (this.isNullOrBlank()) return 0xff222831.toInt()
    return runCatching { android.graphics.Color.parseColor(this) }.getOrDefault(0xff222831.toInt())
}

private fun Long.toPesoPrice(): String = "P%,d".format(this)

private fun Any?.toLongPrice(): Long {
    return when (this) {
        is Number -> toLong()
        is String -> replace("P", "").replace(",", "").trim().toLongOrNull() ?: 0
        else -> 0
    }
}

private fun Map<String, String>.toBuyerVisibleOrderStatus(): String {
    val statuses = values.toList()
    if (statuses.isEmpty() || statuses.any { it == "pending_acceptance" }) return "pending_seller_acceptance"
    if (statuses.any { it == "cancelled" }) return "cancelled"
    if (statuses.any { it == "return_requested" }) return "return_requested"
    if (statuses.any { it == "refunded" }) return "refunded"
    if (statuses.any { it == "rejected" }) return "seller_rejected"
    val rank = statuses.minOf { it.fulfillmentRank() }
    return when (rank) {
        5 -> "delivered"
        4 -> "shipped"
        3 -> "ready_to_ship"
        2 -> "packed"
        else -> "seller_accepted"
    }
}

private fun String.fulfillmentRank(): Int {
    return when (this) {
        "delivered" -> 5
        "shipped" -> 4
        "ready_to_ship" -> 3
        "packed" -> 2
        "accepted" -> 1
        else -> 0
    }
}

private fun String.toSellerId(): String = "seller_$this"
