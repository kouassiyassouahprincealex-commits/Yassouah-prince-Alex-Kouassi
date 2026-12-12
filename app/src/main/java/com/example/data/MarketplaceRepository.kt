package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Vous devez être connecté avec Google pour effectuer cette action.")
  }

  fun observeAvailableProducts(): Flow<List<Product>> = flow {
    val uid = requireUserId()
    val path = "products"
    emitAll(
      db.collection(path)
        .whereEqualTo("status", ProductStatus.AVAILABLE.name)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logStreamErrorIfActive(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeMyProducts(sellerId: String): Flow<List<Product>> {
    if (sellerId.isBlank()) return emptyFlow()
    val path = "products"
    return db.collection(path)
      .whereEqualTo("sellerId", sellerId)
      .snapshots()
      .map { snapshot ->
        snapshot
          .toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .catch { error ->
        logStreamErrorIfActive(error, OperationType.LIST, path, sellerId)
        throw error
      }
  }

  fun observeMyPurchases(buyerId: String): Flow<List<Order>> {
    if (buyerId.isBlank()) return emptyFlow()
    val path = "orders"
    return db.collection(path)
      .whereEqualTo("buyerId", buyerId)
      .snapshots()
      .map { snapshot ->
        snapshot
          .toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .catch { error ->
        logStreamErrorIfActive(error, OperationType.LIST, path, buyerId)
        throw error
      }
  }

  fun observeMySales(sellerId: String): Flow<List<Order>> {
    if (sellerId.isBlank()) return emptyFlow()
    val path = "orders"
    return db.collection(path)
      .whereEqualTo("sellerId", sellerId)
      .snapshots()
      .map { snapshot ->
        snapshot
          .toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
      }
      .catch { error ->
        logStreamErrorIfActive(error, OperationType.LIST, path, sellerId)
        throw error
      }
  }

  fun observeFavoriteIds(userId: String): Flow<Set<String>> {
    if (userId.isBlank()) return emptyFlow()
    val path = "users/$userId/favorites"
    return db.collection("users")
      .document(userId)
      .collection("favorites")
      .snapshots()
      .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
      .catch { error ->
        logStreamErrorIfActive(error, OperationType.LIST, path, userId)
        throw error
      }
  }

  suspend fun createProduct(
    sellerName: String,
    title: String,
    description: String,
    category: ProductCategory,
    condition: ProductCondition,
    price: Long,
    stock: Long,
    location: String?,
    imageBase64: String?,
  ): Result<String> {
    var docPath = "products"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim()
      val cleanDesc = description.trim()
      val cleanSeller = sellerName.trim().ifBlank { "Vendeur Niamké" }.take(60)
      val cleanLocation = location?.trim()?.take(60)?.takeIf { it.isNotEmpty() }
      val cleanImage = imageBase64?.takeIf { it.isNotBlank() && it.length <= 150_000 }

      require(cleanTitle.length in 3..80) { "Le titre doit contenir entre 3 et 80 caractères." }
      require(cleanDesc.length in 10..600) { "La description doit contenir entre 10 et 600 caractères." }
      require(price in 1L..100_000_000L) { "Le prix doit être compris entre 1 et 100 000 000 FCFA." }
      require(stock in 1L..9999L) { "La quantité en stock doit être entre 1 et 9999." }

      val docRef = db.collection("products").document()
      docPath = docRef.path

      val payload =
        mapOf(
          "sellerId" to uid,
          "sellerName" to cleanSeller,
          "title" to cleanTitle,
          "description" to cleanDesc,
          "category" to category.name,
          "condition" to condition.name,
          "price" to price,
          "stock" to stock,
          "location" to cleanLocation,
          "imageBase64" to cleanImage,
          "status" to ProductStatus.AVAILABLE.name,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateProduct(
    productId: String,
    sellerName: String,
    title: String,
    description: String,
    category: ProductCategory,
    condition: ProductCondition,
    price: Long,
    stock: Long,
    location: String?,
    imageBase64: String?,
    status: ProductStatus,
  ): Result<Unit> {
    val docPath = "products/$productId"
    return try {
      requireUserId()
      require(productId.isNotBlank()) { "Identifiant produit invalide." }
      val cleanTitle = title.trim()
      val cleanDesc = description.trim()
      val cleanSeller = sellerName.trim().ifBlank { "Vendeur Niamké" }.take(60)
      val cleanLocation = location?.trim()?.take(60) ?: ""

      require(cleanTitle.length in 3..80) { "Le titre doit contenir entre 3 et 80 caractères." }
      require(cleanDesc.length in 10..600) { "La description doit contenir entre 10 et 600 caractères." }
      require(price in 1L..100_000_000L) { "Le prix doit être compris entre 1 et 100 000 000 FCFA." }
      require(stock in 0L..9999L) { "Le stock doit être entre 0 et 9999." }

      val updates = mutableMapOf<String, Any>(
        "sellerName" to cleanSeller,
        "title" to cleanTitle,
        "description" to cleanDesc,
        "category" to category.name,
        "condition" to condition.name,
        "price" to price,
        "stock" to stock,
        "location" to cleanLocation,
        "status" to status.name,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!imageBase64.isNullOrBlank() && imageBase64.length <= 150_000) {
        updates["imageBase64"] = imageBase64
      }

      db.collection("products").document(productId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleProductStatus(productId: String, newStatus: ProductStatus): Result<Unit> {
    val docPath = "products/$productId"
    return try {
      requireUserId()
      require(productId.isNotBlank()) { "Identifiant produit invalide." }
      db.collection("products")
        .document(productId)
        .update(
          mapOf(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteProduct(productId: String): Result<Unit> {
    val docPath = "products/$productId"
    return try {
      requireUserId()
      require(productId.isNotBlank()) { "Identifiant produit invalide." }
      db.collection("products").document(productId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun placeOrder(
    product: Product,
    buyerName: String,
    quantity: Int,
    deliveryAddress: String,
    note: String?,
  ): Result<String> {
    var docPath = "orders"
    return try {
      val uid = requireUserId()
      require(product.id.isNotBlank()) { "Produit introuvable." }
      require(product.sellerId != uid) { "Vous ne pouvez pas commander votre propre article." }
      require(product.statusEnum == ProductStatus.AVAILABLE) { "Cet article n'est plus disponible." }
      val qty = quantity.toLong()
      require(qty in 1L..99L) { "La quantité doit être comprise entre 1 et 99." }
      val cleanAddress = deliveryAddress.trim()
      require(cleanAddress.length in 3..150) {
        "L'adresse de livraison doit contenir entre 3 et 150 caractères."
      }
      val cleanBuyer = buyerName.trim().ifBlank { "Acheteur Niamké" }.take(60)
      val cleanSeller = product.sellerName.trim().ifBlank { "Vendeur Niamké" }.take(60)
      val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
      val totalPrice = product.price * qty

      val docRef = db.collection("orders").document()
      docPath = docRef.path

      val payload =
        mapOf(
          "buyerId" to uid,
          "buyerName" to cleanBuyer,
          "sellerId" to product.sellerId,
          "sellerName" to cleanSeller,
          "productId" to product.id,
          "productTitle" to product.title.take(80),
          "unitPrice" to product.price,
          "quantity" to qty,
          "totalPrice" to totalPrice,
          "deliveryAddress" to cleanAddress,
          "note" to cleanNote,
          "status" to OrderStatus.PENDING.name,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
    val docPath = "orders/$orderId"
    return try {
      requireUserId()
      require(orderId.isNotBlank()) { "Identifiant commande invalide." }
      db.collection("orders")
        .document(orderId)
        .update(
          mapOf(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleFavorite(productId: String, isCurrentlyFavorite: Boolean): Result<Unit> {
    val uidOrFallback = auth.currentUser?.uid ?: "unauthenticated"
    val docPath = "users/$uidOrFallback/favorites/$productId"
    return try {
      val uid = requireUserId()
      require(productId.isNotBlank()) { "Identifiant produit invalide." }
      val favRef =
        db.collection("users").document(uid).collection("favorites").document(productId)
      if (isCurrentlyFavorite) {
        favRef.delete().await()
      } else {
        favRef
          .set(
            mapOf(
              "productId" to productId,
              "createdAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(
        e,
        if (isCurrentlyFavorite) OperationType.DELETE else OperationType.CREATE,
        docPath,
      )
      Result.failure(e)
    }
  }

  private fun logStreamErrorIfActive(
    error: Throwable,
    operationType: OperationType,
    path: String,
    expectedUid: String,
  ) {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
      handleFirestoreError(exceptionToLog, operationType, path)
    }
  }
}
