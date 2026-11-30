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

package com.google.ai.edge.gallery.runtime.aicore

import android.content.Context
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.ModelDownloadStatus
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.google.ai.edge.gallery.data.ModelDownloader
import com.google.ai.edge.gallery.data.ModelUnavailability
import com.google.ai.edge.gallery.data.ModelUnavailabilityReason
import com.google.ai.edge.gallery.data.Task
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/**
 * [ModelDownloader] stub when system-managed AICore / ML Kit GenAI is disabled.
 */
class AICoreModelDownloader(
  private val context: Context,
  private val coroutineScope: CoroutineScope? = null,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ModelDownloader {

  override suspend fun queryStatus(model: Model): ModelDownloadStatus =
    ModelDownloadStatus(
      status = ModelDownloadStatusType.UNAVAILABLE,
      unavailability =
        ModelUnavailability(
          reason = ModelUnavailabilityReason.AICORE_UNAVAILABLE,
          guideUrl = AICORE_ACCESS_GUIDE_URL,
        ),
    )

  override fun download(
    task: Task?,
    model: Model,
    includeExtraDataFiles: Boolean,
    onStatusUpdated: (Model, ModelDownloadStatus) -> Unit,
  ) {
    onStatusUpdated(
      model,
      ModelDownloadStatus(
        status = ModelDownloadStatusType.FAILED,
        errorMessage = "System AICore is disabled in this open build; please import a local model.",
      ),
    )
  }

  override val supportsCancel: Boolean
    get() = false

  override fun cancel(model: Model) {}

  override suspend fun delete(model: Model) {}

  companion object {
    const val AICORE_ACCESS_GUIDE_URL =
      "https://developers.google.com/ml-kit/genai/aicore-dev-preview"
  }
}
