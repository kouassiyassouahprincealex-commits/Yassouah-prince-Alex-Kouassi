package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ImageUtils
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductCondition
import com.example.data.ProductStatus
import com.example.ui.components.categoryIcon
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SellProductScreen(
  editingProduct: Product?,
  isSubmitting: Boolean,
  onBack: (() -> Unit)?,
  onSubmit: (
    title: String,
    description: String,
    category: ProductCategory,
    condition: ProductCondition,
    price: Long,
    stock: Long,
    location: String?,
    imageBase64: String?,
    status: ProductStatus,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var title by remember(editingProduct?.id) { mutableStateOf(editingProduct?.title ?: "") }
  var description by remember(editingProduct?.id) {
    mutableStateOf(editingProduct?.description ?: "")
  }
  var priceText by remember(editingProduct?.id) {
    mutableStateOf(editingProduct?.price?.toString() ?: "")
  }
  var stockText by remember(editingProduct?.id) {
    mutableStateOf((editingProduct?.stock ?: 1L).toString())
  }
  var location by remember(editingProduct?.id) {
    mutableStateOf(editingProduct?.location ?: "")
  }
  var category by remember(editingProduct?.id) {
    mutableStateOf(editingProduct?.categoryEnum ?: ProductCategory.MODE)
  }
  var condition by remember(editingProduct?.id) {
    mutableStateOf(editingProduct?.conditionEnum ?: ProductCondition.NEUF)
  }
  var imageBase64 by remember(editingProduct?.id) {
    mutableStateOf(editingProduct?.imageBase64)
  }
  var isProcessingPhoto by remember { mutableStateOf(false) }

  var titleError by remember { mutableStateOf<String?>(null) }
  var priceError by remember { mutableStateOf<String?>(null) }
  var stockError by remember { mutableStateOf<String?>(null) }
  var descriptionError by remember { mutableStateOf<String?>(null) }
  var photoError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        isProcessingPhoto = true
        photoError = null
        scope.launch {
          val encoded = ImageUtils.encodeUriToBase64(context, uri)
          isProcessingPhoto = false
          if (encoded != null) {
            imageBase64 = encoded
          } else {
            photoError = "Impossible de traiter cette image. Essayez une autre photo."
          }
        }
      }
    }

  val content: @Composable (Modifier) -> Unit = { contentModifier ->
    Box(
      modifier = contentModifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (onBack == null) {
          Text(
            text = stringResource(R.string.sell_screen_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Ajoutez une photo, fixez votre prix en FCFA et publiez immédiatement.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        // Photo picker card
        val decodedPreview = remember(imageBase64) { ImageUtils.decodeBase64ToImageBitmap(imageBase64) }
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(172.dp)
              .clip(MaterialTheme.shapes.large)
              .background(MaterialTheme.colorScheme.surfaceContainerLow)
              .clickable(enabled = !isProcessingPhoto && !isSubmitting) {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
              .testTag("pick_photo_box"),
          contentAlignment = Alignment.Center,
        ) {
          if (decodedPreview != null) {
            Image(
              bitmap = decodedPreview,
              contentDescription = stringResource(R.string.cd_product_photo),
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
              modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            ) {
              IconButton(
                onClick = { imageBase64 = null },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Retirer la photo")
              }
            }
          } else if (isProcessingPhoto) {
            CircularProgressIndicator()
          } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Filled.AddPhotoAlternate,
                contentDescription = stringResource(R.string.cd_pick_photo),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(38.dp),
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Ajouter une photo de l'article",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Optionnel • Galerie photo sécurisée",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        if (photoError != null) {
          Text(
            text = photoError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it.take(80)
            titleError = null
          },
          label = { Text("Titre de l'article *") },
          placeholder = { Text("Ex: Robe pagne wax, Smartphone...") },
          isError = titleError != null,
          supportingText = {
            Text(titleError ?: "${title.trim().length}/80 caractères (min. 3)")
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("sell_title_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = priceText,
            onValueChange = { input ->
              priceText = input.filter { it.isDigit() }.take(9)
              priceError = null
            },
            label = { Text("Prix (FCFA) *") },
            placeholder = { Text("15000") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = priceError != null,
            supportingText = priceError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.weight(1.4f).testTag("sell_price_input"),
          )

          OutlinedTextField(
            value = stockText,
            onValueChange = { input ->
              stockText = input.filter { it.isDigit() }.take(4)
              stockError = null
            },
            label = { Text("Quantité *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = stockError != null,
            supportingText = stockError?.let { msg -> { Text(msg) } },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("sell_stock_input"),
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Catégorie", style = MaterialTheme.typography.titleSmall)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ProductCategory.entries.forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat.labelFr) },
                leadingIcon = {
                  Icon(
                    imageVector = categoryIcon(cat),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                modifier = Modifier.testTag("sell_category_${cat.name}"),
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("État de l'article", style = MaterialTheme.typography.titleSmall)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ProductCondition.entries.forEach { cond ->
              FilterChip(
                selected = condition == cond,
                onClick = { condition = cond },
                label = { Text(cond.labelFr) },
                leadingIcon =
                  if (condition == cond) {
                    {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  } else {
                    null
                  },
                modifier = Modifier.testTag("sell_condition_${cond.name}"),
              )
            }
          }
        }

        OutlinedTextField(
          value = location,
          onValueChange = { location = it.take(60) },
          label = { Text("Ville / Quartier (optionnel)") },
          placeholder = { Text("Ex: Abidjan, Cocody") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("sell_location_input"),
        )

        OutlinedTextField(
          value = description,
          onValueChange = {
            description = it.take(600)
            descriptionError = null
          },
          label = { Text("Description détaillée *") },
          placeholder = { Text("Décrivez la taille, la couleur, les détails et le retrait...") },
          isError = descriptionError != null,
          supportingText = {
            Text(descriptionError ?: "${description.trim().length}/600 caractères (min. 10)")
          },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth().testTag("sell_description_input"),
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = {
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val parsedPrice = priceText.toLongOrNull() ?: 0L
            val parsedStock = stockText.toLongOrNull() ?: -1L

            var hasError = false
            if (cleanTitle.length !in 3..80) {
              titleError = "Le titre doit contenir entre 3 et 80 caractères."
              hasError = true
            }
            if (parsedPrice !in 1L..100_000_000L) {
              priceError = "Prix invalide (min. 1 FCFA)."
              hasError = true
            }
            val minStock = if (editingProduct == null) 1L else 0L
            if (parsedStock !in minStock..9999L) {
              stockError = if (minStock == 1L) "Min. 1 unité." else "Stock invalide."
              hasError = true
            }
            if (cleanDesc.length !in 10..600) {
              descriptionError = "La description doit contenir au moins 10 caractères."
              hasError = true
            }

            if (!hasError) {
              onSubmit(
                cleanTitle,
                cleanDesc,
                category,
                condition,
                parsedPrice,
                parsedStock,
                location.trim().ifBlank { null },
                imageBase64,
                editingProduct?.statusEnum ?: ProductStatus.AVAILABLE,
              )
            }
          },
          enabled = !isSubmitting && !isProcessingPhoto,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("sell_submit_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Publication...")
          } else {
            Text(
              text =
                if (editingProduct == null) {
                  stringResource(R.string.publish_button)
                } else {
                  stringResource(R.string.save_changes_button)
                },
              style = MaterialTheme.typography.titleMedium,
            )
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }

  if (onBack != null) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              if (editingProduct == null) {
                stringResource(R.string.sell_screen_title)
              } else {
                stringResource(R.string.edit_screen_title)
              }
            )
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("sell_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
              )
            }
          },
        )
      }
    ) { innerPadding ->
      content(Modifier.padding(innerPadding))
    }
  } else {
    content(modifier)
  }
}
