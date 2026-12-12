package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartItem
import com.example.data.MarketplaceRepository
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductCondition
import com.example.data.ProductStatus
import com.example.data.UiState
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MarketplaceViewModel(
  private val repository: MarketplaceRepository,
  val currentUserId: String,
  val currentUserName: String,
) : ViewModel() {

  val marketplaceProducts: StateFlow<UiState<List<Product>>> =
    repository.observeAvailableProducts().toUiStateFlow("observeAvailableProducts")

  val myProducts: StateFlow<UiState<List<Product>>> =
    repository.observeMyProducts(currentUserId).toUiStateFlow("observeMyProducts")

  val myPurchases: StateFlow<UiState<List<Order>>> =
    repository.observeMyPurchases(currentUserId).toUiStateFlow("observeMyPurchases")

  val mySales: StateFlow<UiState<List<Order>>> =
    repository.observeMySales(currentUserId).toUiStateFlow("observeMySales")

  val favoriteIds: StateFlow<Set<String>> =
    repository
      .observeFavoriteIds(currentUserId)
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Error observing favorites", firestoreError ?: error)
        emit(emptySet())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet(),
      )

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedCategory = MutableStateFlow<ProductCategory?>(null)
  val selectedCategory: StateFlow<ProductCategory?> = _selectedCategory.asStateFlow()

  private val _favoritesOnly = MutableStateFlow(false)
  val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

  private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
  val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun selectCategory(category: ProductCategory?) {
    _selectedCategory.value = category
  }

  fun toggleFavoritesOnly() {
    _favoritesOnly.update { !it }
  }

  fun addToCart(product: Product, quantity: Int = 1) {
    if (product.sellerId == currentUserId) return
    _cartItems.update { current ->
      val existing = current.firstOrNull { it.product.id == product.id }
      val maxStock = product.stock.toInt().coerceAtLeast(1)
      if (existing != null) {
        val nextQty = (existing.quantity + quantity).coerceIn(1, maxStock)
        current.map {
          if (it.product.id == product.id) it.copy(product = product, quantity = nextQty) else it
        }
      } else {
        current + CartItem(product = product, quantity = quantity.coerceIn(1, maxStock))
      }
    }
  }

  fun updateCartQuantity(productId: String, newQuantity: Int) {
    _cartItems.update { current ->
      if (newQuantity <= 0) {
        current.filterNot { it.product.id == productId }
      } else {
        current.map { item ->
          if (item.product.id == productId) {
            val maxStock = item.product.stock.toInt().coerceAtLeast(1)
            item.copy(quantity = newQuantity.coerceIn(1, maxStock))
          } else {
            item
          }
        }
      }
    }
  }

  fun removeFromCart(productId: String) {
    _cartItems.update { current -> current.filterNot { it.product.id == productId } }
  }

  fun clearCart() {
    _cartItems.value = emptyList()
  }

  fun toggleFavorite(productId: String, onError: (String) -> Unit = {}) {
    val isCurrentlyFav = favoriteIds.value.contains(productId)
    viewModelScope.launch {
      val result = repository.toggleFavorite(productId, isCurrentlyFav)
      result.onFailure { error ->
        onError(friendlyFirestoreMessage(error, "Impossible de modifier les favoris."))
      }
    }
  }

  fun publishProduct(
    title: String,
    description: String,
    category: ProductCategory,
    condition: ProductCondition,
    price: Long,
    stock: Long,
    location: String?,
    imageBase64: String?,
    onResult: (Result<String>) -> Unit,
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.createProduct(
          sellerName = currentUserName,
          title = title,
          description = description,
          category = category,
          condition = condition,
          price = price,
          stock = stock,
          location = location,
          imageBase64 = imageBase64,
        )
      _isSubmitting.value = false
      onResult(result)
    }
  }

  fun editProduct(
    productId: String,
    title: String,
    description: String,
    category: ProductCategory,
    condition: ProductCondition,
    price: Long,
    stock: Long,
    location: String?,
    imageBase64: String?,
    status: ProductStatus,
    onResult: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.updateProduct(
          productId = productId,
          sellerName = currentUserName,
          title = title,
          description = description,
          category = category,
          condition = condition,
          price = price,
          stock = stock,
          location = location,
          imageBase64 = imageBase64,
          status = status,
        )
      _isSubmitting.value = false
      onResult(result)
    }
  }

  fun toggleProductStatus(product: Product, onResult: (Result<Unit>) -> Unit) {
    val nextStatus =
      if (product.statusEnum == ProductStatus.AVAILABLE) {
        ProductStatus.SOLD
      } else {
        ProductStatus.AVAILABLE
      }
    viewModelScope.launch {
      onResult(repository.toggleProductStatus(product.id, nextStatus))
    }
  }

  fun deleteProduct(productId: String, onResult: (Result<Unit>) -> Unit) {
    viewModelScope.launch {
      onResult(repository.deleteProduct(productId))
    }
  }

  fun orderSingleProduct(
    product: Product,
    quantity: Int,
    deliveryAddress: String,
    note: String?,
    onResult: (Result<String>) -> Unit,
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result =
        repository.placeOrder(
          product = product,
          buyerName = currentUserName,
          quantity = quantity,
          deliveryAddress = deliveryAddress,
          note = note,
        )
      _isSubmitting.value = false
      onResult(result)
    }
  }

  fun checkoutCart(
    deliveryAddress: String,
    note: String?,
    onResult: (Result<Int>) -> Unit,
  ) {
    val items = _cartItems.value
    if (items.isEmpty()) {
      onResult(Result.failure(IllegalStateException("Votre panier est vide.")))
      return
    }
    viewModelScope.launch {
      _isSubmitting.value = true
      var successCount = 0
      var lastError: Throwable? = null
      val remaining = mutableListOf<CartItem>()
      for (item in items) {
        val res =
          repository.placeOrder(
            product = item.product,
            buyerName = currentUserName,
            quantity = item.quantity,
            deliveryAddress = deliveryAddress,
            note = note,
          )
        if (res.isSuccess) {
          successCount++
        } else {
          lastError = res.exceptionOrNull()
          remaining.add(item)
        }
      }
      _cartItems.value = remaining
      _isSubmitting.value = false
      if (remaining.isEmpty()) {
        onResult(Result.success(successCount))
      } else {
        onResult(Result.failure(lastError ?: Exception("Certaines commandes ont échoué.")))
      }
    }
  }

  fun updateOrderStatus(orderId: String, newStatus: OrderStatus, onResult: (Result<Unit>) -> Unit) {
    viewModelScope.launch {
      onResult(repository.updateOrderStatus(orderId, newStatus))
    }
  }

  private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error in $label", rootError)
        emit(UiState.Error(friendlyFirestoreMessage(rootError, "Erreur lors du chargement.")))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private companion object {
    const val TAG = "MarketplaceVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
