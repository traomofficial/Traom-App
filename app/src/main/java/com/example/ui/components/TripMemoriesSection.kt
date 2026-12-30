package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.MAX_TRIP_MEMORIES
import com.example.data.model.Trip
import com.example.data.model.TripMemory
import com.example.data.model.isAdmin
import com.example.ui.theme.TraomBorder
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomGoldSoft
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TripMemoriesSection(
  trip: Trip,
  memories: List<TripMemory>,
  currentUserId: String,
  onUploadMemory: (photoBase64: String, caption: String, onDone: (Boolean) -> Unit) -> Unit,
  onDeleteMemory: (TripMemory) -> Unit,
  onUpdateSharedAlbumUrl: (rawUrl: String, onDone: (Boolean) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val clipboardManager = LocalClipboardManager.current
  val isAdmin = trip.isAdmin(currentUserId)
  val isFull = memories.size >= MAX_TRIP_MEMORIES

  var isEncodingPhoto by remember { mutableStateOf(false) }
  var pendingEncodedPhoto by remember { mutableStateOf<String?>(null) }
  var pendingCaption by remember { mutableStateOf("") }
  var isUploading by remember { mutableStateOf(false) }

  var selectedMemory by remember { mutableStateOf<TripMemory?>(null) }
  var showAlbumLinkDialog by remember { mutableStateOf(false) }
  var albumUrlDraft by remember(trip.sharedAlbumUrl) { mutableStateOf(trip.sharedAlbumUrl) }
  var isSavingAlbumUrl by remember { mutableStateOf(false) }

  val memoryPhotoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        isEncodingPhoto = true
        scope.launch {
          val encoded =
            withContext(Dispatchers.IO) {
              uriToBase64(
                context = context,
                uri = uri,
                maxDimension = 1440,
                quality = 86,
                maxBase64Chars = 320_000,
              )
            }
          isEncodingPhoto = false
          if (encoded != null) {
            pendingEncodedPhoto = encoded
            pendingCaption = ""
          } else {
            Toast.makeText(context, "Could not prepare photo — try another image", Toast.LENGTH_SHORT).show()
          }
        }
      }
    }

  TraomCard(modifier = modifier.fillMaxWidth().testTag("trip_memories_section")) {
    // Header Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Surface(
          color = TraomGoldSoft,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.5f)),
        ) {
          Icon(
            imageVector = Icons.Filled.Collections,
            contentDescription = "Trip Memories",
            tint = TraomGold,
            modifier = Modifier.padding(8.dp).size(18.dp),
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "Shared Trip Memories",
            style = MaterialTheme.typography.titleMedium,
            color = TraomTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${memories.size}/$MAX_TRIP_MEMORIES Top Highlights • HD Vault",
            style = MaterialTheme.typography.labelSmall,
            color = TraomTextSecondary,
          )
        }
      }
      if (!isFull) {
        Button(
          onClick = {
            if (!isEncodingPhoto) {
              memoryPhotoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            }
          },
          enabled = !isEncodingPhoto,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.heightIn(min = 40.dp).testTag("trip_memory_add_button"),
        ) {
          if (isEncodingPhoto) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              color = TraomOnGold,
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = Icons.Filled.AddPhotoAlternate,
              contentDescription = "Add trip highlight",
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Photo", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }
        }
      } else {
        Surface(
          color = TraomGoldSoft,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.5f)),
        ) {
          Text(
            text = "$MAX_TRIP_MEMORIES/$MAX_TRIP_MEMORIES Full",
            style = MaterialTheme.typography.labelSmall,
            color = TraomGold,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Hybrid External Shared Album Link Strip (0 KB server load for unlimited original photos)
    Surface(
      color = TraomSurfaceElevated,
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, TraomBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Filled.Link,
              contentDescription = null,
              tint = TraomGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Full Crew Album (Google Photos / Drive)",
              style = MaterialTheme.typography.labelMedium,
              color = TraomTextPrimary,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (isAdmin) {
            TextButton(
              onClick = {
                albumUrlDraft = trip.sharedAlbumUrl
                showAlbumLinkDialog = true
              },
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
              modifier = Modifier.testTag("trip_album_link_edit_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "Edit shared album link",
                tint = TraomGold,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (trip.sharedAlbumUrl.isBlank()) "Link Album" else "Edit",
                color = TraomGold,
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
        if (trip.sharedAlbumUrl.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = trip.sharedAlbumUrl,
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = {
                runCatching {
                  context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(trip.sharedAlbumUrl)))
                }.onFailure {
                  Toast.makeText(context, "Could not open album link", Toast.LENGTH_SHORT).show()
                }
              },
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("trip_album_open_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Open Album", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(trip.sharedAlbumUrl))
                Toast.makeText(context, "Album link copied", Toast.LENGTH_SHORT).show()
              },
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, TraomBorder),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.heightIn(min = 40.dp).testTag("trip_album_copy_button"),
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "Copy album link", tint = TraomGold, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Copy", color = TraomTextPrimary, style = MaterialTheme.typography.labelMedium)
            }
          }
        } else {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              if (isAdmin) {
                "Attach a Google Photos or Drive album link so your crew can share unlimited full-resolution originals with zero server load."
              } else {
                "Ask a trip admin to link a Google Photos or Drive album for unlimited original photos."
              },
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Top 10 Highlights Grid or Empty State
    if (memories.isEmpty()) {
      Surface(
        color = TraomSurfaceElevated.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TraomBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = Icons.Filled.PhotoLibrary,
            contentDescription = null,
            tint = TraomGold.copy(alpha = 0.8f),
            modifier = Modifier.size(32.dp),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "No trip highlights yet",
            style = MaterialTheme.typography.titleSmall,
            color = TraomTextPrimary,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Pin up to $MAX_TRIP_MEMORIES best crew photos right inside this trip.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
        }
      }
    } else {
      val rows = memories.chunked(2)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            rowItems.forEach { memory ->
              TripMemoryTile(
                memory = memory,
                onClick = { selectedMemory = memory },
                modifier = Modifier.weight(1f),
              )
            }
            if (rowItems.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }
  }

  // Caption & Confirm Upload Dialog
  pendingEncodedPhoto?.let { encoded ->
    val previewBmp = rememberBase64ImageBitmap(encoded, targetMaxDimPx = 900)
    AlertDialog(
      onDismissRequest = { if (!isUploading) pendingEncodedPhoto = null },
      containerColor = TraomSurface,
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      title = {
        Text(
          text = "Add Trip Highlight (${memories.size + 1}/$MAX_TRIP_MEMORIES)",
          color = TraomTextPrimary,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .aspectRatio(1.35f)
                .clip(RoundedCornerShape(14.dp))
                .background(TraomSurfaceElevated),
            contentAlignment = Alignment.Center,
          ) {
            if (previewBmp != null) {
              Image(
                bitmap = previewBmp,
                contentDescription = "Memory preview",
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              CircularProgressIndicator(color = TraomGold, modifier = Modifier.size(28.dp))
            }
          }
          Spacer(modifier = Modifier.height(12.dp))
          TraomTextField(
            value = pendingCaption,
            onValueChange = { if (it.length <= 180) pendingCaption = it },
            label = "Caption (optional)",
            placeholder = "Sunset at Solang Valley...",
            testTag = "trip_memory_caption_input",
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (!isUploading) {
              isUploading = true
              onUploadMemory(encoded, pendingCaption.trim()) { ok ->
                isUploading = false
                if (ok) pendingEncodedPhoto = null
              }
            }
          },
          enabled = !isUploading,
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          modifier = Modifier.testTag("trip_memory_upload_confirm_button"),
        ) {
          if (isUploading) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = TraomOnGold, strokeWidth = 2.dp)
          } else {
            Text("Upload Highlight", fontWeight = FontWeight.Bold)
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = { if (!isUploading) pendingEncodedPhoto = null },
          enabled = !isUploading,
        ) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }

  // Link Shared Album Dialog (Admin)
  if (showAlbumLinkDialog) {
    AlertDialog(
      onDismissRequest = { if (!isSavingAlbumUrl) showAlbumLinkDialog = false },
      containerColor = TraomSurface,
      properties = TraomDialogProperties,
      modifier = Modifier.traomDialogModifier(),
      title = {
        Text(
          text = "Link Shared Crew Album",
          color = TraomTextPrimary,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column {
          Text(
            text = "Paste your Google Photos or Google Drive shared album link (https://). Leave empty to unlink.",
            style = MaterialTheme.typography.bodySmall,
            color = TraomTextSecondary,
          )
          Spacer(modifier = Modifier.height(10.dp))
          TraomTextField(
            value = albumUrlDraft,
            onValueChange = { if (it.length <= 500) albumUrlDraft = it },
            label = "Shared Album HTTPS URL",
            placeholder = "https://photos.app.goo.gl/...",
            testTag = "trip_album_url_input",
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (!isSavingAlbumUrl) {
              isSavingAlbumUrl = true
              onUpdateSharedAlbumUrl(albumUrlDraft.trim()) { ok ->
                isSavingAlbumUrl = false
                if (ok) showAlbumLinkDialog = false
              }
            }
          },
          enabled = !isSavingAlbumUrl,
          colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
          modifier = Modifier.testTag("trip_album_url_save_button"),
        ) {
          if (isSavingAlbumUrl) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = TraomOnGold, strokeWidth = 2.dp)
          } else {
            Text("Save Link", fontWeight = FontWeight.Bold)
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = { if (!isSavingAlbumUrl) showAlbumLinkDialog = false },
          enabled = !isSavingAlbumUrl,
        ) {
          Text("Cancel", color = TraomTextSecondary)
        }
      },
    )
  }

  // Full-Screen Lightbox Dialog
  selectedMemory?.let { memory ->
    TripMemoryLightboxDialog(
      memory = memory,
      canDelete = memory.uploadedBy == currentUserId || isAdmin,
      onDismiss = { selectedMemory = null },
      onSaveToGallery = {
        scope.launch {
          val ok = withContext(Dispatchers.IO) { saveBase64PhotoToGallery(context, memory.photoBase64, trip.name) }
          Toast.makeText(
            context,
            if (ok) "Saved to Gallery (Pictures/Traom)" else "Could not save photo",
            Toast.LENGTH_SHORT,
          ).show()
        }
      },
      onDelete = {
        onDeleteMemory(memory)
        selectedMemory = null
      },
    )
  }
}

@Composable
private fun TripMemoryTile(
  memory: TripMemory,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bitmap = rememberBase64ImageBitmap(memory.photoBase64, targetMaxDimPx = 720)
  Box(
    modifier =
      modifier
        .aspectRatio(1.05f)
        .clip(RoundedCornerShape(14.dp))
        .background(TraomSurfaceElevated)
        .clickable(onClick = onClick)
        .testTag("trip_memory_tile_${memory.id}"),
  ) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap,
        contentDescription = memory.caption.ifBlank { "Trip memory by ${memory.uploaderName}" },
        contentScale = ContentScale.Crop,
        filterQuality = FilterQuality.High,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = TraomGold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
      }
    }
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))
          )
          .padding(horizontal = 8.dp, vertical = 7.dp),
    ) {
      Column {
        if (memory.caption.isNotBlank()) {
          Text(
            text = memory.caption,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = memory.uploaderName.ifBlank { "Crew" },
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.78f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun TripMemoryLightboxDialog(
  memory: TripMemory,
  canDelete: Boolean,
  onDismiss: () -> Unit,
  onSaveToGallery: () -> Unit,
  onDelete: () -> Unit,
) {
  val bitmap = rememberBase64ImageBitmap(memory.photoBase64, targetMaxDimPx = 1600)
  val dateLabel =
    remember(memory.createdAt) {
      memory.createdAt?.toDate()?.let {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(it)
      }.orEmpty()
    }
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.94f)).padding(16.dp),
    ) {
      IconButton(
        onClick = onDismiss,
        modifier =
          Modifier.align(Alignment.TopEnd)
            .background(Color.White.copy(alpha = 0.14f), CircleShape)
            .size(48.dp)
            .testTag("trip_memory_lightbox_close"),
      ) {
        Icon(Icons.Filled.Close, contentDescription = "Close photo", tint = Color.White)
      }

      Column(
        modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (bitmap != null) {
          Image(
            bitmap = bitmap,
            contentDescription = memory.caption.ifBlank { "Trip highlight photo" },
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.High,
            modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).clip(RoundedCornerShape(16.dp)),
          )
        } else {
          CircularProgressIndicator(color = TraomGold)
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (memory.caption.isNotBlank()) {
          Text(
            text = memory.caption,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.height(4.dp))
        }
        Text(
          text = buildString {
            append("Added by ${memory.uploaderName.ifBlank { "Crew" }}")
            if (dateLabel.isNotBlank()) append(" • $dateLabel")
          },
          style = MaterialTheme.typography.bodySmall,
          color = Color.White.copy(alpha = 0.72f),
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = onSaveToGallery,
            colors = ButtonDefaults.buttonColors(containerColor = TraomGold, contentColor = TraomOnGold),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("trip_memory_save_gallery_button"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save to Gallery", fontWeight = FontWeight.Bold)
          }
          if (canDelete) {
            OutlinedButton(
              onClick = onDelete,
              border = BorderStroke(1.dp, TraomError),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("trip_memory_delete_button"),
            ) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = TraomError, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Delete", color = TraomError, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }
}

private fun saveBase64PhotoToGallery(context: Context, photoBase64: String, tripName: String): Boolean {
  return runCatching {
    val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
    val safeTrip = tripName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "Trip" }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val fileName = "TRAOM_${safeTrip}_$stamp.jpg"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values =
        ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
          put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
          put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Traom")
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
      val uri =
        context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: return false
      context.contentResolver.openOutputStream(uri)?.use { out -> out.write(bytes) } ?: return false
      values.clear()
      values.put(MediaStore.Images.Media.IS_PENDING, 0)
      context.contentResolver.update(uri, values, null, null)
      true
    } else {
      val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Traom")
      if (!dir.exists()) dir.mkdirs()
      val file = File(dir, fileName)
      FileOutputStream(file).use { it.write(bytes) }
      true
    }
  }.getOrDefault(false)
}
