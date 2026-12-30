package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ParsedUpiQr
import com.example.ui.components.TraomTextField
import com.example.ui.components.decodeQrFromLuminanceSource
import com.example.ui.components.decodeQrFromUriSuspend
import com.example.ui.components.parseUpiQrUri
import com.example.ui.theme.TraomBackground
import com.example.ui.theme.TraomError
import com.example.ui.theme.TraomGold
import com.example.ui.theme.TraomOnGold
import com.example.ui.theme.TraomSuccess
import com.example.ui.theme.TraomSurface
import com.example.ui.theme.TraomSurfaceElevated
import com.example.ui.theme.TraomTextPrimary
import com.example.ui.theme.TraomTextSecondary
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.PlanarYUVLuminanceSource
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.launch

@Composable
fun UpiQrScannerDialog(
  onDismiss: () -> Unit,
  onQrDecoded: (ParsedUpiQr) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var manualQrInput by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var isDecodingGallery by remember { mutableStateOf(false) }
  var torchEnabled by remember { mutableStateOf(false) }
  var detectedPreview by remember { mutableStateOf<ParsedUpiQr?>(null) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
      if (!granted) {
        errorText = "Camera permission denied. Upload a QR photo from Gallery or enter a UPI ID below."
      }
    }

  val galleryQrPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        isDecodingGallery = true
        errorText = null
        scope.launch {
          val raw = decodeQrFromUriSuspend(context, uri)
          val parsed = raw?.let { parseUpiQrUri(it) }
          isDecodingGallery = false
          if (parsed != null) {
            detectedPreview = parsed
          } else if (!raw.isNullOrBlank()) {
            errorText = "QR scanned, but it is not a UPI payment code (${raw.take(45)})."
          } else {
            errorText = "No readable QR code found in this image. Try a clearer crop or enter UPI ID below."
          }
        }
      }
    }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.safeDrawingPadding()
          .padding(vertical = 12.dp)
          .widthIn(max = 440.dp)
          .fillMaxWidth(0.92f)
          .testTag("upi_qr_scanner_dialog"),
      color = TraomSurface,
      border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.6f)),
      shape = RoundedCornerShape(24.dp),
    ) {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.QrCodeScanner,
              contentDescription = null,
              tint = TraomGold,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Scan UPI QR Code",
              style = MaterialTheme.typography.titleLarge,
              color = TraomTextPrimary,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close Scanner", tint = TraomTextSecondary)
          }
        }

        val confirmed = detectedPreview
        if (confirmed != null) {
          // Instant Verified QR Details Card so user immediately sees PhonePe/GPay/Paytm payee info!
          Surface(
            color = TraomSuccess.copy(alpha = 0.14f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.2.dp, TraomSuccess),
            modifier = Modifier.fillMaxWidth().testTag("qr_decoded_details_card"),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = "UPI QR Verified",
                  tint = TraomSuccess,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "UPI QR Detected",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = TraomSuccess,
                )
              }
              Text(
                text = "Payee: ${confirmed.merchantName}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TraomTextPrimary,
              )
              Text(
                text = "UPI ID: ${confirmed.upiId}",
                style = MaterialTheme.typography.bodyMedium,
                color = TraomGold,
              )
              if (confirmed.amountText.isNotBlank()) {
                Text(
                  text = "Preset Amount: ₹${confirmed.amountText}",
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                  color = TraomTextPrimary,
                )
              }
              if (confirmed.note.isNotBlank()) {
                Text(
                  text = "Note: ${confirmed.note}",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    detectedPreview = null
                    errorText = null
                  },
                  modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, TraomGold),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                  Text("Scan Again", color = TraomGold, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                  onClick = { onQrDecoded(confirmed) },
                  modifier = Modifier.weight(1.3f).heightIn(min = 46.dp).testTag("qr_proceed_to_pay_button"),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = TraomGold,
                      contentColor = TraomOnGold,
                    ),
                ) {
                  Text("Proceed to Pay", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }
        } else {
          // CameraX Preview Box with ML Kit + rowStride-safe ZXing fallback + Torch + Tap-to-Focus
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(250.dp)
                .background(TraomBackground, RoundedCornerShape(18.dp))
                .border(1.5.dp, TraomGold, RoundedCornerShape(18.dp))
                .padding(1.5.dp)
                .clip(RoundedCornerShape(16.5.dp)),
            contentAlignment = Alignment.Center,
          ) {
            if (hasCameraPermission) {
              QrCameraPreview(
                torchEnabled = torchEnabled,
                onQrUpiDetected = { parsed ->
                  errorText = null
                  detectedPreview = parsed
                },
                onNonUpiDetected = { raw ->
                  errorText = "Non-UPI QR detected (${raw.take(36)}). Point at a GPay / PhonePe / Paytm UPI QR."
                },
              )
              // Gold reticle overlay
              Box(
                modifier =
                  Modifier.size(172.dp)
                    .border(2.dp, TraomGold, RoundedCornerShape(16.dp))
                    .background(Color.Transparent)
              )
              // Torch toggle button
              Surface(
                onClick = { torchEnabled = !torchEnabled },
                color = Color(0xAA000000),
                shape = CircleShape,
                border = BorderStroke(1.dp, TraomGold.copy(alpha = 0.7f)),
                modifier =
                  Modifier.align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(40.dp)
                    .testTag("qr_torch_toggle"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                    contentDescription = if (torchEnabled) "Turn off flash" else "Turn on flash",
                    tint = if (torchEnabled) TraomGold else TraomTextPrimary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              Text(
                text = "Tap preview to focus • Any GPay / PhonePe / Paytm / BharatQR",
                style = MaterialTheme.typography.labelSmall,
                color = TraomTextPrimary,
                textAlign = TextAlign.Center,
                modifier =
                  Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .background(Color(0xBB000000), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
              )
            } else {
              Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CameraAlt,
                  contentDescription = null,
                  tint = TraomGold,
                  modifier = Modifier.size(36.dp),
                )
                Text(
                  text = "Allow camera access to scan merchant QR codes live",
                  style = MaterialTheme.typography.bodySmall,
                  color = TraomTextSecondary,
                  textAlign = TextAlign.Center,
                )
                Button(
                  onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = TraomGold,
                      contentColor = TraomOnGold,
                    ),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text("Grant Camera Access", fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          // Gallery QR picker + quick manual UPI ID/link input
          OutlinedButton(
            onClick = {
              errorText = null
              galleryQrPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            enabled = !isDecodingGallery,
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("qr_pick_gallery_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TraomGold),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          ) {
            if (isDecodingGallery) {
              CircularProgressIndicator(
                color = TraomGold,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Scanning QR Photo...", color = TraomGold, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
              Icon(
                imageVector = Icons.Filled.PhotoLibrary,
                contentDescription = null,
                tint = TraomGold,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Upload QR Photo from Gallery", color = TraomGold, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(modifier = Modifier.weight(1f)) {
              TraomTextField(
                value = manualQrInput,
                onValueChange = {
                  manualQrInput = it
                  errorText = null
                },
                label = "Or enter UPI ID / QR link",
                placeholder = "merchant@ybl or name@okicici",
                testTag = "qr_manual_upi_input",
              )
            }
            Button(
              onClick = {
                val parsed = parseUpiQrUri(manualQrInput)
                if (parsed != null) {
                  detectedPreview = parsed
                } else {
                  errorText = "Enter a valid UPI ID (name@bank) or upi://pay link."
                }
              },
              enabled = manualQrInput.trim().isNotEmpty(),
              modifier = Modifier.heightIn(min = 54.dp),
              shape = RoundedCornerShape(14.dp),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = TraomGold,
                  contentColor = TraomOnGold,
                  disabledContainerColor = TraomSurfaceElevated,
                ),
            ) {
              Text("Use", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
          }
        }

        errorText?.let { msg ->
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = TraomError,
          )
        }
      }
    }
  }
}

private fun unpackYPlaneRespectingRowStride(imageProxy: ImageProxy): ByteArray? {
  val plane = imageProxy.planes.firstOrNull() ?: return null
  val width = imageProxy.width
  val height = imageProxy.height
  val rowStride = plane.rowStride
  val pixelStride = plane.pixelStride
  val buffer = plane.buffer
  buffer.rewind()

  if (rowStride == width && pixelStride == 1 && buffer.remaining() >= width * height) {
    return ByteArray(width * height).also { buffer.get(it) }
  }

  val packed = ByteArray(width * height)
  val rowBytes = ByteArray(rowStride)
  for (row in 0 until height) {
    val toRead = minOf(rowStride, buffer.remaining())
    if (toRead <= 0) break
    buffer.get(rowBytes, 0, toRead)
    if (pixelStride == 1) {
      System.arraycopy(rowBytes, 0, packed, row * width, minOf(width, toRead))
    } else {
      var col = 0
      var srcIdx = 0
      while (col < width && srcIdx < toRead) {
        packed[row * width + col] = rowBytes[srcIdx]
        col++
        srcIdx += pixelStride
      }
    }
  }
  return packed
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun QrCameraPreview(
  torchEnabled: Boolean,
  onQrUpiDetected: (ParsedUpiQr) -> Unit,
  onNonUpiDetected: (String) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
  val detectedValidUpi = remember { AtomicBoolean(false) }
  val mlKitScanner = remember {
    BarcodeScanning.getClient(
      BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    )
  }
  var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
  var boundCamera by remember { mutableStateOf<Camera?>(null) }

  LaunchedEffect(torchEnabled, boundCamera) {
    runCatching {
      val cam = boundCamera ?: return@LaunchedEffect
      if (cam.cameraInfo.hasFlashUnit()) {
        cam.cameraControl.enableTorch(torchEnabled)
      }
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      runCatching { boundCamera?.cameraControl?.enableTorch(false) }
      runCatching { boundProvider?.unbindAll() }
      runCatching { mlKitScanner.close() }
      boundCamera = null
      boundProvider = null
      analyzerExecutor.shutdown()
    }
  }

  AndroidView(
    factory = { ctx ->
      val previewView =
        PreviewView(ctx).apply {
          implementationMode = PreviewView.ImplementationMode.COMPATIBLE
          scaleType = PreviewView.ScaleType.FILL_CENTER
          setOnTouchListener { view, event ->
            if (event.action == MotionEvent.ACTION_UP) {
              val point = meteringPointFactory.createPoint(event.x, event.y)
              val action =
                FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                  .setAutoCancelDuration(3, TimeUnit.SECONDS)
                  .build()
              runCatching { boundCamera?.cameraControl?.startFocusAndMetering(action) }
              view.performClick()
            }
            true
          }
        }
      val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
      cameraProviderFuture.addListener(
        {
          val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
          boundProvider = cameraProvider
          val preview =
            Preview.Builder().build().also {
              it.surfaceProvider = previewView.surfaceProvider
            }

          @Suppress("DEPRECATION")
          val analysis =
            ImageAnalysis.Builder()
              .setTargetResolution(Size(1280, 720))
              .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
              .build()
              .apply {
                setAnalyzer(analyzerExecutor) { imageProxy ->
                  if (detectedValidUpi.get()) {
                    imageProxy.close()
                    return@setAnalyzer
                  }
                  val handleRawText: (String) -> Boolean = { raw ->
                    val parsed = parseUpiQrUri(raw)
                    if (parsed != null) {
                      if (detectedValidUpi.compareAndSet(false, true)) {
                        ContextCompat.getMainExecutor(ctx).execute { onQrUpiDetected(parsed) }
                      }
                      true
                    } else {
                      ContextCompat.getMainExecutor(ctx).execute { onNonUpiDetected(raw) }
                      false
                    }
                  }

                  val mediaImage = imageProxy.image
                  if (mediaImage != null) {
                    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                    mlKitScanner
                      .process(inputImage)
                      .addOnSuccessListener(analyzerExecutor) { barcodes ->
                        val raw = barcodes.firstNotNullOfOrNull { it.rawValue?.trim()?.takeIf(String::isNotBlank) }
                        if (!raw.isNullOrBlank()) {
                          handleRawText(raw)
                        } else if (!detectedValidUpi.get()) {
                          // Fallback to rowStride-unpacked ZXing (handles inverted/emulator frames cleanly)
                          val yBytes = runCatching { unpackYPlaneRespectingRowStride(imageProxy) }.getOrNull()
                          if (yBytes != null) {
                            val source =
                              PlanarYUVLuminanceSource(
                                yBytes,
                                imageProxy.width,
                                imageProxy.height,
                                0,
                                0,
                                imageProxy.width,
                                imageProxy.height,
                                false,
                              )
                            val zxingText = decodeQrFromLuminanceSource(source)
                            if (!zxingText.isNullOrBlank()) {
                              handleRawText(zxingText)
                            }
                          }
                        }
                      }
                      .addOnCompleteListener(analyzerExecutor) {
                        imageProxy.close()
                      }
                  } else {
                    try {
                      val yBytes = runCatching { unpackYPlaneRespectingRowStride(imageProxy) }.getOrNull()
                      if (yBytes != null) {
                        val source =
                          PlanarYUVLuminanceSource(
                            yBytes,
                            imageProxy.width,
                            imageProxy.height,
                            0,
                            0,
                            imageProxy.width,
                            imageProxy.height,
                            false,
                          )
                        val zxingText = decodeQrFromLuminanceSource(source)
                        if (!zxingText.isNullOrBlank()) {
                          handleRawText(zxingText)
                        }
                      }
                    } finally {
                      imageProxy.close()
                    }
                  }
                }
              }

          runCatching {
            cameraProvider.unbindAll()
            val camera =
              cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis,
              )
            boundCamera = camera
            if (torchEnabled && camera.cameraInfo.hasFlashUnit()) {
              camera.cameraControl.enableTorch(true)
            }
          }
        },
        ContextCompat.getMainExecutor(ctx),
      )
      previewView
    },
    modifier = Modifier.fillMaxSize(),
  )
}
