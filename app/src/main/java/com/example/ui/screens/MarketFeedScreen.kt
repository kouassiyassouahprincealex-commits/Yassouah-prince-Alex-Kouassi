package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductCard
import com.example.ui.components.categoryIcon

@Composable
fun MarketFeedScreen(
  productsState: UiState<List<Product>>,
  favoriteIds: Set<String>,
  currentUserId: String,
  searchQuery: String,
  selectedCategory: ProductCategory?,
  favoritesOnly: Boolean,
  cartCount: Int,
  onSearchQueryChange: (String) -> Unit,
  onSelectCategory: (ProductCategory?) -> Unit,
  onToggleFavoritesOnly: () -> Unit,
  onOpenCart: () -> Unit,
  onOpenSell: () -> Unit,
  onProductClick: (Product) -> Unit,
  onToggleFavorite: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize()) {
    // Editorial Header
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.tagline_market),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
      ) {
        IconButton(
          onClick = onOpenCart,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("open_cart_button"),
        ) {
          BadgedBox(
            badge = {
              if (cartCount > 0) {
                Badge(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                  Text(cartCount.toString())
                }
              }
            }
          ) {
            Icon(
              imageVector = Icons.Filled.ShoppingCart,
              contentDescription = stringResource(R.string.cd_cart),
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    // Search field
    OutlinedTextField(
      value = searchQuery,
      onValueChange = onSearchQueryChange,
      placeholder = { Text(stringResource(R.string.search_placeholder)) },
      leadingIcon = {
        Icon(imageVector = Icons.Filled.Search, contentDescription = null)
      },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = { onSearchQueryChange("") }) {
            Icon(imageVector = Icons.Filled.Close, contentDescription = "Effacer")
          }
        }
      },
      singleLine = true,
      shape = MaterialTheme.shapes.large,
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .testTag("market_search_input"),
    )

    Spacer(modifier = Modifier.height(10.dp))

    // Category & Favorites filter bar
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        FilterChip(
          selected = favoritesOnly,
          onClick = onToggleFavoritesOnly,
          label = { Text("Favoris") },
          leadingIcon = {
            Icon(
              imageVector = if (favoritesOnly) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          modifier = Modifier.testTag("filter_favorites_chip"),
        )
      }
      item {
        FilterChip(
          selected = selectedCategory == null,
          onClick = { onSelectCategory(null) },
          label = { Text(stringResource(R.string.category_all)) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
          modifier = Modifier.testTag("category_all_chip"),
        )
      }
      items(ProductCategory.entries) { category ->
        FilterChip(
          selected = selectedCategory == category,
          onClick = {
            onSelectCategory(if (selectedCategory == category) null else category)
          },
          label = { Text(category.labelFr) },
          leadingIcon = {
            Icon(
              imageVector = categoryIcon(category),
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
          modifier = Modifier.testTag("category_chip_${category.name}"),
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    when (productsState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Card(
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
              )
          ) {
            Text(
              text = productsState.message,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      }
      is UiState.Success -> {
        val filteredProducts by
          remember(productsState.data, searchQuery, selectedCategory, favoritesOnly, favoriteIds) {
            derivedStateOf {
              val q = searchQuery.trim().lowercase()
              productsState.data.filter { p ->
                val matchesQuery =
                  q.isEmpty() ||
                    p.title.lowercase().contains(q) ||
                    p.description.lowercase().contains(q) ||
                    p.sellerName.lowercase().contains(q) ||
                    (p.location?.lowercase()?.contains(q) == true)
                val matchesCat = selectedCategory == null || p.categoryEnum == selectedCategory
                val matchesFav = !favoritesOnly || favoriteIds.contains(p.id)
                matchesQuery && matchesCat && matchesFav
              }
            }
          }

        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 164.dp),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          // Featured Hero Banner
          if (searchQuery.isBlank() && selectedCategory == null && !favoritesOnly) {
            item(span = { GridItemSpan(maxLineSpan) }) {
              HeroMarketBanner(
                activeCount = productsState.data.size,
                onOpenSell = onOpenSell,
              )
            }
          }

          if (filteredProducts.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
              EmptyStateCard(
                illustrationRes = R.drawable.img_hero_market,
                contentDescription = stringResource(R.string.cd_hero_market),
                title = stringResource(R.string.empty_market_title),
                subtitle = stringResource(R.string.empty_market_subtitle),
                actionLabel = stringResource(R.string.publish_button),
                onAction = onOpenSell,
              )
            }
          } else {
            items(filteredProducts, key = { it.id }) { product ->
              ProductCard(
                product = product,
                isFavorite = favoriteIds.contains(product.id),
                isOwnProduct = product.sellerId == currentUserId,
                onClick = { onProductClick(product) },
                onToggleFavorite = { onToggleFavorite(product.id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HeroMarketBanner(
  activeCount: Int,
  onOpenSell: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(156.dp)
        .clip(MaterialTheme.shapes.extraLarge)
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_hero_market),
      contentDescription = stringResource(R.string.cd_hero_market),
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              colors =
                listOf(
                  Color.Black.copy(alpha = 0.78f),
                  Color.Black.copy(alpha = 0.35f),
                )
            )
          )
    )
    Column(
      modifier = Modifier.fillMaxSize().padding(18.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = if (activeCount > 0) "$activeCount articles en ligne" else "Nouveau marché",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.tertiaryContainer,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Vendez vos articles sans commission cachée",
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
        )
      }
      FilledTonalButton(
        onClick = onOpenSell,
        modifier = Modifier.testTag("hero_sell_cta"),
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "Mettre en vente")
      }
    }
  }
}
