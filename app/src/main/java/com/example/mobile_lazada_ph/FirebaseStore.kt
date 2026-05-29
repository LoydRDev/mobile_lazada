package com.example.mobile_lazada_ph

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import java.security.MessageDigest

data class CustomerProfile(
    val fullName: String = "Loyd Reyes",
    val lazadaId: String = "9999329914015",
    val phone: String = "09459675312",
    val email: String = "",
    val role: String = "buyer",
    val verified: Boolean = false,
    val profileImageUri: String = ""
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

data class OrderEvent(
    val eventId: String,
    val orderId: String,
    val sellerId: String,
    val actorId: String,
    val actorRole: String,
    val type: String,
    val fromStatus: String,
    val toStatus: String,
    val message: String,
    val sortIndex: Long
)

private data class OrderEventWrite(
    val id: String,
    val data: Map<String, Any?>
)

data class SellerProductForm(
    val name: String,
    val price: Long,
    val stock: Long,
    val tag: String,
    val description: String = "",
    val variants: List<String> = emptyList(),
    val imageUri: String = ""
)

data class ProductCategory(
    val id: String,
    val name: String,
    val slug: String,
    val subcategories: List<String> = emptyList(),
    val sortOrder: Long = 0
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
                    verified = document.getBoolean("verified") ?: false,
                    profileImageUri = document.getString("profileImageUri") ?: ""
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
            verified = false,
            profileImageUri = ""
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
                "profileImageUri" to "",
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
                        verified = document.getBoolean("verified") ?: false,
                        profileImageUri = document.getString("profileImageUri") ?: ""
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
        profileImageUri: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val previousProfile = profile
        val updatedProfile = previousProfile.copy(
            fullName = fullName,
            phone = phone,
            email = email,
            profileImageUri = profileImageUri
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
                "profileImageUri" to profileImageUri,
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

    fun registerSellerAccount(
        accountForm: RegistrationForm,
        shopName: String,
        pickupAddress: String,
        sellerPhone: String,
        onResult: (Boolean, SellerProfile?, String?) -> Unit
    ) {
        registerBuyer(accountForm) { accountCreated, accountError ->
            if (!accountCreated) {
                onResult(false, null, accountError ?: "Seller account registration failed.")
                return@registerBuyer
            }
            registerSeller(shopName, pickupAddress, sellerPhone, onResult)
        }
    }

    fun updateSellerProfile(
        seller: SellerProfile,
        shopName: String,
        pickupAddress: String,
        phone: String,
        onResult: (Boolean, SellerProfile?, String?) -> Unit
    ) {
        val db = firestore
        if (db == null || seller.sellerId.isBlank()) {
            onResult(false, null, "Firestore is not configured.")
            return
        }

        val updatedSeller = seller.copy(
            shopName = shopName,
            pickupAddress = pickupAddress,
            phone = phone
        )
        val sellerUpdates = mapOf(
            "shopName" to updatedSeller.shopName,
            "pickupAddress" to updatedSeller.pickupAddress,
            "phone" to updatedSeller.phone,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.runBatch { batch ->
            batch.set(db.collection(SELLERS_COLLECTION).document(updatedSeller.sellerId), sellerUpdates, SetOptions.merge())
            batch.set(
                db.collection(USERS_COLLECTION).document(updatedSeller.ownerUserId),
                mapOf("sellerId" to updatedSeller.sellerId, "role" to "seller", "updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge()
            )
        }.addOnSuccessListener {
            onResult(true, updatedSeller, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Seller profile update failed", error)
            onResult(false, null, error.localizedMessage ?: "Seller profile update failed.")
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

    fun loadProductCategories(onResult: (List<ProductCategory>, String?) -> Unit) {
        val db = firestore
        if (db == null) {
            onResult(emptyList(), "Firestore is not configured.")
            return
        }

        db.collection(CATEGORIES_COLLECTION)
            .get()
            .addOnSuccessListener { snapshot ->
                val categories = snapshot.documents
                    .map { document ->
                        ProductCategory(
                            id = document.getString("id") ?: document.id,
                            name = document.getString("name") ?: document.id,
                            slug = document.getString("slug") ?: document.id,
                            subcategories = document.get("subcategories").toStringList(),
                            sortOrder = document.getLong("sortOrder")
                                ?: document.getLong("__storeIndex")
                                ?: 0
                        )
                    }
                    .filter { it.name.isNotBlank() }
                    .sortedWith(compareBy<ProductCategory> { it.sortOrder }.thenBy { it.name.lowercase() })
                onResult(categories, null)
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "Product categories load failed", error)
                onResult(emptyList(), error.localizedMessage ?: "Product categories load failed.")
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
                "image" to form.imageUri.ifBlank { null },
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

    fun updateSellerProduct(productDocId: String, form: SellerProductForm, onResult: (Boolean, String?) -> Unit) {
        val db = firestore
        if (db == null || productDocId.isBlank()) {
            onResult(false, "Firestore is not configured.")
            return
        }

        db.collection(PRODUCTS_COLLECTION).document(productDocId).update(
            mapOf(
                "name" to form.name,
                "title" to form.name,
                "price" to form.price,
                "stock" to form.stock,
                "tag" to form.tag.ifBlank { "Seller" },
                "category" to form.tag.ifBlank { "Seller" },
                "description" to form.description,
                "image" to form.imageUri.ifBlank { null },
                "variants" to form.variants,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Seller product update failed", error)
            onResult(false, error.localizedMessage ?: "Product update failed.")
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
        val sellerGroups = items.groupBy { it.product.sellerId.ifBlank { "unassigned_seller" } }
        val sellerIds = sellerGroups.keys.toList()
        val orderMap = mapOf(
            "id" to orderId,
            "orderId" to orderId,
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
            "source" to "mobile",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
            "__storeIndex" to System.currentTimeMillis()
        )
        val orderRef = db.collection(ORDERS_COLLECTION).document(orderId)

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

            transaction.set(orderRef, orderMap)
            transaction.set(db.collection(WEB_ORDERS_COLLECTION).document(orderId), orderMap, SetOptions.merge())
            val orderCreatedEvent = orderEventMap(
                orderId = orderId,
                type = "order_created",
                fromStatus = "",
                toStatus = "pending_seller_acceptance",
                actorRole = "buyer",
                message = "Buyer placed the order."
            )
            transaction.set(db.collection(ORDER_EVENTS_COLLECTION).document(orderCreatedEvent.id), orderCreatedEvent.data)
            transaction.set(db.collection(WEB_ORDER_EVENTS_COLLECTION).document(orderCreatedEvent.id), orderCreatedEvent.data, SetOptions.merge())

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
                transaction.set(db.collection(WEB_SELLER_ORDERS_COLLECTION).document("${sellerId}_$orderId"), sellerOrder, SetOptions.merge())
                transaction.set(
                    db.collection(SELLERS_COLLECTION).document(sellerId).collection(SELLER_ORDER_SUBCOLLECTION).document(orderId),
                    sellerOrder
                )
                val sellerEvent = orderEventMap(
                    orderId = orderId,
                    sellerId = sellerId,
                    type = "seller_order_created",
                    fromStatus = "",
                    toStatus = "pending_acceptance",
                    actorRole = "system",
                    message = "Seller received a new order."
                )
                transaction.set(db.collection(ORDER_EVENTS_COLLECTION).document(sellerEvent.id), sellerEvent.data)
                transaction.set(db.collection(WEB_ORDER_EVENTS_COLLECTION).document(sellerEvent.id), sellerEvent.data, SetOptions.merge())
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

        val collectionNames = listOf(SELLER_ORDERS_COLLECTION, WEB_SELLER_ORDERS_COLLECTION)
        val ordersById = linkedMapOf<String, SellerOrder>()
        val errors = mutableListOf<String>()
        var pendingLoads = collectionNames.size

        collectionNames.forEach { collectionName ->
            db.collection(collectionName)
                .whereEqualTo("sellerId", sellerId)
                .get()
                .addOnSuccessListener { snapshot ->
                    snapshot.documents.mapNotNull { it.toSellerOrder() }.forEach { order ->
                        ordersById["${order.sellerId}_${order.orderId}"] = order
                    }
                    pendingLoads -= 1
                    if (pendingLoads == 0) {
                        onResult(ordersById.values.sortedByDescending { it.orderId }, null)
                    }
                }
                .addOnFailureListener { error ->
                    Log.w(TAG, "Seller orders load failed from $collectionName", error)
                    errors.add(error.localizedMessage ?: "$collectionName seller orders failed.")
                    pendingLoads -= 1
                    if (pendingLoads == 0) {
                        val orders = ordersById.values.sortedByDescending { it.orderId }
                        onResult(orders, if (orders.isEmpty()) errors.firstOrNull() else null)
                    }
                }
        }
    }

    fun listenSellerOrders(sellerId: String = profile.lazadaId, onResult: (List<SellerOrder>, String?) -> Unit): () -> Unit {
        val db = firestore
        if (db == null) {
            onResult(emptyList(), "Firestore is not configured.")
            return {}
        }
        if (sellerId.isBlank()) {
            onResult(emptyList(), "Seller account is not available.")
            return {}
        }

        val collectionNames = listOf(SELLER_ORDERS_COLLECTION, WEB_SELLER_ORDERS_COLLECTION)
        val resultsByCollection = mutableMapOf<String, List<SellerOrder>>()
        val errors = mutableMapOf<String, String>()
        val registrations = mutableListOf<ListenerRegistration>()

        fun emitOrders() {
            val orders = linkedMapOf<String, SellerOrder>()
            collectionNames.forEach { collectionName ->
                resultsByCollection[collectionName].orEmpty().forEach { order ->
                    orders["${order.sellerId}_${order.orderId}"] = order
                }
            }
            val sortedOrders = orders.values.sortedByDescending { it.orderId }
            onResult(sortedOrders, if (sortedOrders.isEmpty()) errors.values.firstOrNull() else null)
        }

        collectionNames.forEach { collectionName ->
            val registration = db.collection(collectionName)
                .whereEqualTo("sellerId", sellerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Seller orders listener failed from $collectionName", error)
                        errors[collectionName] = error.localizedMessage ?: "$collectionName seller orders failed."
                        emitOrders()
                        return@addSnapshotListener
                    }
                    errors.remove(collectionName)
                    resultsByCollection[collectionName] = snapshot?.documents.orEmpty().mapNotNull { it.toSellerOrder() }
                    emitOrders()
                }
            registrations.add(registration)
        }

        return { registrations.forEach { it.remove() } }
    }

    fun loadBuyerOrders(onResult: (List<BuyerOrder>, String?) -> Unit) {
        val db = firestore
        val userId = profile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(emptyList(), "Firestore is not configured.")
            return
        }

        val queryTargets = mutableListOf(
            ORDERS_COLLECTION to ("buyerId" to userId),
            ORDERS_COLLECTION to ("userId" to userId),
            WEB_ORDERS_COLLECTION to ("buyerId" to userId),
            WEB_ORDERS_COLLECTION to ("userId" to userId)
        )
        if (profile.email.isNotBlank()) {
            queryTargets.add(ORDERS_COLLECTION to ("customerEmail" to profile.email))
            queryTargets.add(WEB_ORDERS_COLLECTION to ("customerEmail" to profile.email))
        }

        val ordersById = linkedMapOf<String, BuyerOrder>()
        val errors = mutableListOf<String>()
        var pendingLoads = queryTargets.size

        queryTargets.forEach { (collectionName, fieldFilter) ->
            val (field, value) = fieldFilter
            db.collection(collectionName)
                .whereEqualTo(field, value)
                .get()
                .addOnSuccessListener { snapshot ->
                    snapshot.documents.mapNotNull { it.toBuyerOrder() }.forEach { order ->
                        ordersById[order.orderId] = order
                    }
                    pendingLoads -= 1
                    if (pendingLoads == 0) {
                        onResult(ordersById.values.sortedByDescending { it.orderId }, null)
                    }
                }
                .addOnFailureListener { error ->
                    Log.w(TAG, "Buyer orders load failed from $collectionName.$field", error)
                    errors.add(error.localizedMessage ?: "$collectionName buyer orders failed.")
                    pendingLoads -= 1
                    if (pendingLoads == 0) {
                        val orders = ordersById.values.sortedByDescending { it.orderId }
                        onResult(orders, if (orders.isEmpty()) errors.firstOrNull() else null)
                    }
                }
        }
    }

    fun listenBuyerOrders(onResult: (List<BuyerOrder>, String?) -> Unit): () -> Unit {
        val db = firestore
        val userId = profile.lazadaId
        if (db == null || userId.isBlank()) {
            onResult(emptyList(), "Firestore is not configured.")
            return {}
        }

        val queryTargets = mutableListOf(
            ORDERS_COLLECTION to ("buyerId" to userId),
            ORDERS_COLLECTION to ("userId" to userId),
            WEB_ORDERS_COLLECTION to ("buyerId" to userId),
            WEB_ORDERS_COLLECTION to ("userId" to userId)
        )
        if (profile.email.isNotBlank()) {
            queryTargets.add(ORDERS_COLLECTION to ("customerEmail" to profile.email))
            queryTargets.add(WEB_ORDERS_COLLECTION to ("customerEmail" to profile.email))
        }

        val resultsByQuery = mutableMapOf<Int, List<BuyerOrder>>()
        val errors = mutableMapOf<Int, String>()
        val registrations = mutableListOf<ListenerRegistration>()

        fun emitOrders() {
            val orders = linkedMapOf<String, BuyerOrder>()
            queryTargets.indices.forEach { index ->
                resultsByQuery[index].orEmpty().forEach { order ->
                    orders[order.orderId] = order
                }
            }
            val sortedOrders = orders.values.sortedByDescending { it.orderId }
            onResult(sortedOrders, if (sortedOrders.isEmpty()) errors.values.firstOrNull() else null)
        }

        queryTargets.forEachIndexed { index, (collectionName, fieldFilter) ->
            val (field, value) = fieldFilter
            val registration = db.collection(collectionName)
                .whereEqualTo(field, value)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Buyer orders listener failed from $collectionName.$field", error)
                        errors[index] = error.localizedMessage ?: "$collectionName buyer orders failed."
                        emitOrders()
                        return@addSnapshotListener
                    }
                    errors.remove(index)
                    resultsByQuery[index] = snapshot?.documents.orEmpty().mapNotNull { it.toBuyerOrder() }
                    emitOrders()
                }
            registrations.add(registration)
        }

        return { registrations.forEach { it.remove() } }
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
            val webOrderRef = db.collection(WEB_ORDERS_COLLECTION).document(orderId)
            val sellerOrderRef = db.collection(SELLER_ORDERS_COLLECTION).document(sellerOrderId)
            val webSellerOrderRef = db.collection(WEB_SELLER_ORDERS_COLLECTION).document(sellerOrderId)
            val primaryOrderSnapshot = transaction.get(orderRef)
            val webOrderSnapshot = transaction.get(webOrderRef)
            val sellerOrderSnapshot = transaction.get(sellerOrderRef)
            val webSellerOrderSnapshot = transaction.get(webSellerOrderRef)
            val orderSnapshot = if (primaryOrderSnapshot.exists()) primaryOrderSnapshot else webOrderSnapshot
            val currentStatuses = (orderSnapshot.get("sellerStatuses") as? Map<*, *>)
                ?.mapNotNull { (key, value) ->
                    val currentSellerId = key as? String ?: return@mapNotNull null
                    currentSellerId to value.toString()
                }
                ?.toMap()
                ?: emptyMap()
            val previousBuyerStatus = orderSnapshot.getString("status").orEmpty()
            val previousSellerStatus = currentStatuses[sellerId]
                ?: sellerOrderSnapshot.getString("status")
                ?: webSellerOrderSnapshot.getString("status")
                ?: "pending_acceptance"
            if (!previousSellerStatus.canMoveSellerOrderTo(status, previousBuyerStatus)) {
                throw IllegalStateException(
                    "Cannot move seller order from ${previousSellerStatus.sellerStatusLabel()} to ${status.sellerStatusLabel()}."
                )
            }
            val nextStatuses = currentStatuses + (sellerId to status)
            val buyerStatus = nextStatuses.toBuyerVisibleOrderStatus()
            val buyerUpdates = mutableMapOf<String, Any>(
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

            transaction.set(sellerOrderRef, sellerUpdates, SetOptions.merge())
            transaction.set(webSellerOrderRef, sellerUpdates, SetOptions.merge())
            transaction.set(
                db.collection(SELLERS_COLLECTION).document(sellerId).collection(SELLER_ORDER_SUBCOLLECTION).document(orderId),
                sellerUpdates,
                SetOptions.merge()
            )
            transaction.set(orderRef, buyerUpdates, SetOptions.merge())
            transaction.set(webOrderRef, buyerUpdates, SetOptions.merge())
            val sellerEvent = orderEventMap(
                orderId = orderId,
                sellerId = sellerId,
                type = "seller_status_updated",
                fromStatus = previousSellerStatus,
                toStatus = status,
                actorRole = "seller",
                message = "Seller changed order status to ${status.sellerStatusLabel()}."
            )
            transaction.set(db.collection(ORDER_EVENTS_COLLECTION).document(sellerEvent.id), sellerEvent.data)
            transaction.set(db.collection(WEB_ORDER_EVENTS_COLLECTION).document(sellerEvent.id), sellerEvent.data, SetOptions.merge())
            if (previousBuyerStatus != buyerStatus) {
                val buyerEvent = orderEventMap(
                    orderId = orderId,
                    sellerId = sellerId,
                    type = "buyer_status_updated",
                    fromStatus = previousBuyerStatus,
                    toStatus = buyerStatus,
                    actorRole = "system",
                    message = "Buyer tracking moved to ${buyerStatus.buyerStatusLabel()}."
                )
                transaction.set(db.collection(ORDER_EVENTS_COLLECTION).document(buyerEvent.id), buyerEvent.data)
                transaction.set(db.collection(WEB_ORDER_EVENTS_COLLECTION).document(buyerEvent.id), buyerEvent.data, SetOptions.merge())
            }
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

        db.runTransaction { transaction ->
            val orderRef = db.collection(ORDERS_COLLECTION).document(order.orderId)
            val webOrderRef = db.collection(WEB_ORDERS_COLLECTION).document(order.orderId)
            val primaryOrderSnapshot = transaction.get(orderRef)
            val webOrderSnapshot = transaction.get(webOrderRef)
            val orderSnapshot = if (primaryOrderSnapshot.exists()) primaryOrderSnapshot else webOrderSnapshot
            val previousBuyerStatus = orderSnapshot.getString("status") ?: order.status
            if (!previousBuyerStatus.canMoveBuyerOrderTo(status)) {
                throw IllegalStateException(
                    "Cannot move buyer order from ${previousBuyerStatus.buyerStatusLabel()} to ${status.buyerStatusLabel()}."
                )
            }

            val currentSellerStatuses = (orderSnapshot.get("sellerStatuses") as? Map<*, *>)
                ?.mapNotNull { (key, value) ->
                    val sellerId = key as? String ?: return@mapNotNull null
                    sellerId to value.toString()
                }
                ?.toMap()
                ?.takeIf { it.isNotEmpty() }
                ?: order.sellerStatuses
            val sellerStatuses = currentSellerStatuses.keys.associateWith { status }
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
                "completed" -> {
                    orderUpdates["completionStatus"] = "completed"
                    sellerUpdates["completionStatus"] = "completed"
                    sellerUpdates["payoutStatus"] = "ready_for_payout"
                    sellerUpdates["sellerActionRequired"] = false
                }
                "refunded" -> {
                    orderUpdates["returnStatus"] = "refunded"
                    orderUpdates["paymentStatus"] = "refunded"
                    sellerUpdates["returnStatus"] = "refunded"
                    sellerUpdates["paymentStatus"] = "refunded"
                    sellerUpdates["payoutStatus"] = "refunded"
                }
            }

            transaction.set(orderRef, orderUpdates, SetOptions.merge())
            transaction.set(webOrderRef, orderUpdates, SetOptions.merge())
            currentSellerStatuses.keys.forEach { sellerId ->
                val sellerOrderId = "${sellerId}_${order.orderId}"
                transaction.set(db.collection(SELLER_ORDERS_COLLECTION).document(sellerOrderId), sellerUpdates, SetOptions.merge())
                transaction.set(db.collection(WEB_SELLER_ORDERS_COLLECTION).document(sellerOrderId), sellerUpdates, SetOptions.merge())
                transaction.set(
                    db.collection(SELLERS_COLLECTION).document(sellerId).collection(SELLER_ORDER_SUBCOLLECTION).document(order.orderId),
                    sellerUpdates,
                    SetOptions.merge()
                )
            }
            val buyerEvent = orderEventMap(
                orderId = order.orderId,
                type = "buyer_status_updated",
                fromStatus = previousBuyerStatus,
                toStatus = status,
                actorRole = "buyer",
                message = "Buyer changed order status to ${status.buyerStatusLabel()}."
            )
            transaction.set(db.collection(ORDER_EVENTS_COLLECTION).document(buyerEvent.id), buyerEvent.data)
            transaction.set(db.collection(WEB_ORDER_EVENTS_COLLECTION).document(buyerEvent.id), buyerEvent.data, SetOptions.merge())
            currentSellerStatuses.forEach { (sellerId, previousStatus) ->
                val sellerEvent = orderEventMap(
                    orderId = order.orderId,
                    sellerId = sellerId,
                    type = "seller_status_updated",
                    fromStatus = previousStatus,
                    toStatus = status,
                    actorRole = "system",
                    message = "Seller order synced to ${status.sellerStatusLabel()}."
                )
                transaction.set(db.collection(ORDER_EVENTS_COLLECTION).document(sellerEvent.id), sellerEvent.data)
                transaction.set(db.collection(WEB_ORDER_EVENTS_COLLECTION).document(sellerEvent.id), sellerEvent.data, SetOptions.merge())
            }
        }.addOnSuccessListener {
            onResult(true, null)
        }.addOnFailureListener { error ->
            Log.w(TAG, "Buyer order status update failed", error)
            onResult(false, error.localizedMessage ?: "Order update failed.")
        }
    }

    fun listenOrderEvents(orderId: String, onResult: (List<OrderEvent>, String?) -> Unit): () -> Unit {
        val db = firestore
        if (db == null || orderId.isBlank()) {
            onResult(emptyList(), "Firestore is not configured.")
            return {}
        }

        val collectionNames = listOf(ORDER_EVENTS_COLLECTION, WEB_ORDER_EVENTS_COLLECTION)
        val resultsByCollection = mutableMapOf<String, List<OrderEvent>>()
        val errors = mutableMapOf<String, String>()
        val registrations = mutableListOf<ListenerRegistration>()

        fun emitEvents() {
            val events = linkedMapOf<String, OrderEvent>()
            collectionNames.forEach { collectionName ->
                resultsByCollection[collectionName].orEmpty().forEach { event ->
                    events[event.eventId] = event
                }
            }
            val sortedEvents = events.values.sortedBy { it.sortIndex }
            onResult(sortedEvents, if (sortedEvents.isEmpty()) errors.values.firstOrNull() else null)
        }

        collectionNames.forEach { collectionName ->
            val registration = db.collection(collectionName)
                .whereEqualTo("orderId", orderId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Order events listener failed from $collectionName", error)
                        errors[collectionName] = error.localizedMessage ?: "$collectionName order events failed."
                        emitEvents()
                        return@addSnapshotListener
                    }
                    errors.remove(collectionName)
                    resultsByCollection[collectionName] = snapshot?.documents.orEmpty().mapNotNull { it.toOrderEvent() }
                    emitEvents()
                }
            registrations.add(registration)
        }

        return { registrations.forEach { it.remove() } }
    }

    private fun orderEventMap(
        orderId: String,
        sellerId: String = "",
        type: String,
        fromStatus: String,
        toStatus: String,
        actorRole: String,
        message: String
    ): OrderEventWrite {
        val sortIndex = System.currentTimeMillis()
        val eventId = listOf(orderId, sellerId.ifBlank { "order" }, type, sortIndex.toString())
            .joinToString("_")
            .replace(Regex("[^A-Za-z0-9_\\-]"), "_")
        return OrderEventWrite(
            id = eventId,
            data = mapOf(
                "id" to eventId,
                "eventId" to eventId,
                "orderId" to orderId,
                "sellerId" to sellerId,
                "actorId" to profile.lazadaId,
                "actorRole" to actorRole,
                "actorName" to profile.fullName,
                "type" to type,
                "fromStatus" to fromStatus,
                "toStatus" to toStatus,
                "message" to message,
                "source" to "mobile",
                "createdAt" to FieldValue.serverTimestamp(),
                "__storeIndex" to sortIndex
            )
        )
    }

    companion object {
        private const val TAG = "FirebaseStore"
        private const val USERS_COLLECTION = "lazada_ph_users"
        private const val SELLERS_COLLECTION = "lazada_ph_sellers"
        private const val PRODUCTS_COLLECTION = "lazada_ph_products"
        private const val CATEGORIES_COLLECTION = "lazada_ph_categories"
        private const val ORDERS_COLLECTION = "lazada_ph_orders"
        private const val SELLER_ORDERS_COLLECTION = "lazada_ph_seller_orders"
        private const val WEB_ORDERS_COLLECTION = "orders"
        private const val WEB_SELLER_ORDERS_COLLECTION = "seller_orders"
        private const val ORDER_EVENTS_COLLECTION = "lazada_ph_order_events"
        private const val WEB_ORDER_EVENTS_COLLECTION = "order_events"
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
    val orderId = getString("orderId") ?: getString("id") ?: id
    val items = orderLines(get("items"))
    val customer = get("customer") as? Map<*, *>
    return SellerOrder(
        orderId = orderId,
        sellerId = getString("sellerId") ?: "",
        customerName = getString("customerName") ?: customer?.get("name") as? String ?: "Customer",
        customerPhone = getString("customerPhone") ?: customer?.get("phone") as? String ?: "",
        address = firstAddressText(get("shippingAddress"), get("deliveryAddress"), get("address")),
        items = items,
        itemCount = getLong("itemCount") ?: items.sumOf { it.quantity },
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
    val sellerStatuses = (get("sellerStatuses") as? Map<*, *>)
        ?.mapNotNull { (key, value) ->
            val sellerId = key as? String ?: return@mapNotNull null
            sellerId to value.toString()
        }
        ?.toMap()
        ?: emptyMap()
    val items = orderLines(get("items"))
    val subtotal = get("subtotal").toLongPrice().ifZero { items.sumOf { it.subtotal } }
    val shippingFee = get("shippingFee").toLongPrice()
    val discount = get("discount").toLongPrice()
    return BuyerOrder(
        orderId = orderId,
        sellerStatuses = sellerStatuses,
        address = firstAddressText(get("shippingAddress"), get("deliveryAddress"), get("address")),
        items = items,
        subtotal = subtotal,
        discount = discount,
        voucherCode = getString("voucherCode") ?: "",
        shippingFee = shippingFee,
        deliveryEta = getString("deliveryEta") ?: "2-5 days after seller accepts",
        total = get("total").toLongPrice().ifZero { (subtotal + shippingFee - discount).coerceAtLeast(0) },
        status = getString("status") ?: "pending_seller_acceptance",
        paymentMethod = getString("paymentMethod") ?: "cash_on_delivery",
        paymentStatus = getString("paymentStatus") ?: "unpaid",
        cancellationStatus = getString("cancellationStatus") ?: "none",
        returnStatus = getString("returnStatus") ?: "none"
    )
}

private fun DocumentSnapshot.toOrderEvent(): OrderEvent? {
    val orderId = getString("orderId") ?: return null
    return OrderEvent(
        eventId = getString("eventId") ?: getString("id") ?: id,
        orderId = orderId,
        sellerId = getString("sellerId") ?: "",
        actorId = getString("actorId") ?: "",
        actorRole = getString("actorRole") ?: "system",
        type = getString("type") ?: "order_event",
        fromStatus = getString("fromStatus") ?: "",
        toStatus = getString("toStatus") ?: "",
        message = getString("message") ?: "",
        sortIndex = getLong("__storeIndex") ?: 0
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
        val name = item["name"] as? String
            ?: item["title"] as? String
            ?: item["productName"] as? String
            ?: return@mapNotNull null
        val quantity = item["quantity"].toLongPrice().coerceAtLeast(1)
        val price = item["price"].toLongPrice().ifZero { item["unitPrice"].toLongPrice() }
        OrderLine(
            name = name,
            quantity = quantity,
            price = price,
            subtotal = item["subtotal"].toLongPrice().ifZero { price * quantity }
        )
    }
}

private fun firstAddressText(vararg values: Any?): String {
    return values.firstNotNullOfOrNull { value ->
        when (value) {
            is String -> value.takeIf { it.isNotBlank() }
            is Map<*, *> -> value.addressText().takeIf { it.isNotBlank() }
            else -> null
        }
    }.orEmpty()
}

private fun Map<*, *>.addressText(): String {
    return listOfNotNull(
        this["recipient"] as? String,
        this["name"] as? String,
        this["line"] as? String,
        this["street"] as? String,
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

private inline fun Long.ifZero(defaultValue: () -> Long): Long {
    return if (this == 0L) defaultValue() else this
}

private fun String.canMoveSellerOrderTo(nextStatus: String, buyerStatus: String): Boolean {
    if (this == nextStatus) return true
    if (buyerStatus in setOf("completed", "refunded", "cancelled", "seller_rejected")) return false
    return when (this) {
        "pending_acceptance" -> nextStatus in setOf("accepted", "rejected", "cancelled")
        "accepted" -> nextStatus in setOf("packed", "cancelled")
        "packed" -> nextStatus in setOf("warehouse_transfer", "cancelled")
        "warehouse_transfer" -> nextStatus in setOf("logistics_handover", "cancelled")
        "ready_to_ship" -> nextStatus in setOf("logistics_handover", "cancelled")
        "logistics_handover" -> nextStatus in setOf("shipped", "cancelled")
        "shipped" -> nextStatus == "delivered"
        "return_requested" -> nextStatus == "refunded"
        else -> false
    }
}

private fun String.canMoveBuyerOrderTo(nextStatus: String): Boolean {
    if (this == nextStatus) return true
    return when (this) {
        "pending_seller_acceptance", "seller_accepted" -> nextStatus == "cancelled"
        "delivered" -> nextStatus in setOf("completed", "return_requested")
        else -> false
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
        6 -> "delivered"
        5 -> "shipped"
        4 -> "logistics_handover"
        3 -> "warehouse_transfer"
        2 -> "packed"
        else -> "seller_accepted"
    }
}

private fun String.fulfillmentRank(): Int {
    return when (this) {
        "delivered" -> 6
        "shipped" -> 5
        "logistics_handover", "ready_to_ship" -> 4
        "warehouse_transfer" -> 3
        "packed" -> 2
        "accepted" -> 1
        else -> 0
    }
}

private fun String.toSellerId(): String = "seller_$this"
