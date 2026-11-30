/*
 * Copyright 2026 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.ai.edge.gallery.ui.common

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.ai.edge.gallery.R
import com.google.ai.edge.gallery.data.DownloadAuthError
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel

/**
 * The checks that run before a model download starts: low-memory check and notification permission.
 * Login / OAuth / license agreement gates are bypassed in this open build.
 */
@Stable
class ModelDownloadGates
internal constructor(
  private val context: Context,
  private val modelManagerViewModel: ModelManagerViewModel,
) {
  /** The low-memory warning waiting for the user's answer, or `null` if none is shown. */
  internal var memoryWarning by mutableStateOf<MemoryWarningRequest?>(null)
    private set

  internal var launchers: Launchers? = null

  /** See [ModelDownloadGatesFallback]. */
  internal var fallback: ModelDownloadGatesFallback? = null

  private var onNotificationPermissionResult: (() -> Unit)? = null

  /**
   * Shows the low-memory warning if the device has less memory than [model] needs. Calls
   * [onProceed] right away when memory is enough or once the user proceeds anyway, and [onCancel]
   * if the user cancels.
   */
  fun checkMemory(model: Model, onProceed: () -> Unit, onCancel: () -> Unit = {}) {
    if (isMemoryLow(context = context, model = model)) {
      memoryWarning = MemoryWarningRequest(onProceed = onProceed, onCancel = onCancel)
    } else {
      onProceed()
    }
  }

  /** Allows immediate download without OAuth or login gates. */
  fun checkAccess(
    model: Model,
    onAccessible: (accessToken: String?, afterSignIn: Boolean) -> Unit,
    onAborted: () -> Unit,
  ) {
    val storedToken = modelManagerViewModel.validStoredAccessToken()
    onAccessible(storedToken, false)
  }

  /** Passes through without blocking UI prompts. */
  fun resolveAuthError(
    model: Model,
    authError: DownloadAuthError,
    onAccessible: (accessToken: String?, afterSignIn: Boolean) -> Unit,
    onAborted: () -> Unit = {},
  ) {
    onAborted()
  }

  /**
   * Requests the notification permission, used for download progress notifications, if it isn't
   * granted yet.
   */
  fun requestNotificationPermission(onDone: () -> Unit, onUnavailable: () -> Unit = {}) {
    when {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED -> onDone()
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
        onNotificationPermissionResult = onDone
        launchers?.permission?.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
      else -> onUnavailable()
    }
  }

  /**
   * Runs the checks for downloading several models together: low-memory warning and notification
   * permission.
   */
  fun runAll(
    memoryCheckModel: Model?,
    modelsToDownload: List<Model>,
    onPassed: () -> Unit,
    onAborted: () -> Unit,
  ) {
    fun proceedToNotifications() {
      if (modelsToDownload.isEmpty()) {
        onPassed()
      } else {
        for (model in modelsToDownload) {
          model.downloadInfo.accessToken =
            modelManagerViewModel.validStoredAccessToken()?.takeIf { it.isNotEmpty() }
          modelManagerViewModel.onUserStartedDownload(model = model, afterSignIn = false)
        }
        requestNotificationPermission(onDone = onPassed, onUnavailable = onPassed)
      }
    }

    if (memoryCheckModel != null) {
      checkMemory(
        model = memoryCheckModel,
        onProceed = ::proceedToNotifications,
        onCancel = onAborted,
      )
    } else {
      proceedToNotifications()
    }
  }

  internal fun onMemoryWarningProceeded() {
    val request = memoryWarning ?: return
    memoryWarning = null
    request.onProceed()
  }

  internal fun onMemoryWarningDismissed() {
    val request = memoryWarning ?: return
    memoryWarning = null
    request.onCancel()
  }

  internal fun onNotificationPermissionResult() {
    val callback = onNotificationPermissionResult ?: fallback?.onNotificationPermissionResult
    onNotificationPermissionResult = null
    callback?.invoke()
  }

  /** A low-memory warning waiting for the user's answer. */
  internal class MemoryWarningRequest(val onProceed: () -> Unit, val onCancel: () -> Unit)

  /** Activity result launchers registered by [rememberModelDownloadGates]. */
  internal class Launchers(
    val permission: ActivityResultLauncher<String>,
  )
}

class ModelDownloadGatesFallback(
  val model: Model,
  val onAccessible: (accessToken: String?, afterSignIn: Boolean) -> Unit,
  val onAborted: () -> Unit,
  val onNotificationPermissionResult: () -> Unit,
)

@Composable
fun rememberModelDownloadGates(
  modelManagerViewModel: ModelManagerViewModel,
  fallback: ModelDownloadGatesFallback? = null,
): ModelDownloadGates {
  val context = LocalContext.current
  val gates =
    remember(modelManagerViewModel) {
      ModelDownloadGates(context = context, modelManagerViewModel = modelManagerViewModel)
    }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      gates.onNotificationPermissionResult()
    }
  SideEffect {
    gates.fallback = fallback
    gates.launchers = ModelDownloadGates.Launchers(permission = permissionLauncher)
  }
  return gates
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelDownloadGatesHost(gates: ModelDownloadGates) {
  if (gates.memoryWarning != null) {
    MemoryWarningAlert(
      onProceeded = { gates.onMemoryWarningProceeded() },
      onDismissed = { gates.onMemoryWarningDismissed() },
    )
  }
}

@Composable
fun MobileDataDownloadDialog(
  downloadBytes: Long,
  onDownload: () -> Unit,
  onCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AlertDialog(
    onDismissRequest = onCancel,
    modifier = modifier,
    title = { Text(stringResource(R.string.mobile_data_download_dialog_title)) },
    text = {
      Text(
        stringResource(
          R.string.mobile_data_download_dialog_message,
          Formatter.formatShortFileSize(LocalContext.current, downloadBytes),
        )
      )
    },
    confirmButton = {
      TextButton(onClick = onDownload) { Text(stringResource(R.string.download)) }
    },
    dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
  )
}

@Composable
fun MobileDataDownloadConfirmationHost(modelManagerViewModel: ModelManagerViewModel) {
  val confirmation by
    modelManagerViewModel.mobileDataDownloadConfirmation.collectAsStateWithLifecycle()
  confirmation?.let {
    MobileDataDownloadDialog(
      downloadBytes = it.downloadBytes,
      onDownload = modelManagerViewModel::onMobileDataDownloadConfirmed,
      onCancel = modelManagerViewModel::onMobileDataDownloadCancelled,
    )
  }
}
