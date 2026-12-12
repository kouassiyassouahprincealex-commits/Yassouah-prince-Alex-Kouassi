package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class ProductCategory(val labelFr: String) {
  MODE("Mode"),
  ELECTRONIQUE("Électronique"),
  MAISON("Maison"),
  BEAUTE("Beauté"),
  ARTISANAT("Artisanat"),
  ALIMENTATION("Alimentation"),
  AUTRES("Autres");

  companion object {
    fun fromWire(raw: String?): ProductCategory =
      entries.firstOrNull { it.name == raw } ?: AUTRES
  }
}

enum class ProductCondition(val labelFr: String) {
  NEUF("Neuf"),
  COMME_NEUF("Comme neuf"),
  BON_ETAT("Bon état");

  companion object {
    fun fromWire(raw: String?): ProductCondition =
      entries.firstOrNull { it.name == raw } ?: BON_ETAT
  }
}

enum class ProductStatus(val labelFr: String) {
  AVAILABLE("En vente"),
  SOLD("Vendu");

  companion object {
    fun fromWire(raw: String?): ProductStatus =
      entries.firstOrNull { it.name == raw } ?: AVAILABLE
  }
}

enum class OrderStatus(val labelFr: String) {
  PENDING("En attente"),
  CONFIRMED("Confirmée"),
  SHIPPED("Expédiée"),
  DELIVERED("Livrée"),
  CANCELLED("Annulée");

  companion object {
    fun fromWire(raw: String?): OrderStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

@Keep
@IgnoreExtraProperties
data class Product(
  @DocumentId val id: String = "",
  val sellerId: String = "",
  val sellerName: String = "",
  val title: String = "",
  val description: String = "",
  val category: String = ProductCategory.AUTRES.name,
  val condition: String = ProductCondition.NEUF.name,
  val price: Long = 0L,
  val stock: Long = 1L,
  val location: String? = null,
  val imageBase64: String? = null,
  val status: String = ProductStatus.AVAILABLE.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val categoryEnum: ProductCategory
    get() = ProductCategory.fromWire(category)

  val conditionEnum: ProductCondition
    get() = ProductCondition.fromWire(condition)

  val statusEnum: ProductStatus
    get() = ProductStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class Order(
  @DocumentId val id: String = "",
  val buyerId: String = "",
  val buyerName: String = "",
  val sellerId: String = "",
  val sellerName: String = "",
  val productId: String = "",
  val productTitle: String = "",
  val unitPrice: Long = 0L,
  val quantity: Long = 1L,
  val totalPrice: Long = 0L,
  val deliveryAddress: String = "",
  val note: String? = null,
  val status: String = OrderStatus.PENDING.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val statusEnum: OrderStatus
    get() = OrderStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class Favorite(
  @DocumentId val id: String = "",
  val productId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

data class CartItem(
  val product: Product,
  val quantity: Int = 1,
)

fun formatFcfa(amount: Long): String {
  val formatter = NumberFormat.getIntegerInstance(Locale.FRANCE)
  return "${formatter.format(amount)} FCFA"
}
