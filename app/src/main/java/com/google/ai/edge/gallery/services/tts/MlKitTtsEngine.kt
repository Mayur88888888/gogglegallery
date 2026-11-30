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

package com.google.ai.edge.gallery.services.tts

import android.content.Context
import com.google.ai.edge.gallery.data.supplementary.SpeechAvailability
import com.google.ai.edge.gallery.data.supplementary.SpeechUnavailabilityReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

/**
 * [TtsService] stub when Play-Services ML Kit GenAI Text-to-Speech is disabled.
 */
class MlKitTtsEngine(private val context: Context) : TtsService {

  private val _status =
    MutableStateFlow<TtsServiceStatus>(
      TtsServiceStatus.Failed(
        TtsServiceError.EngineUnavailable("ML Kit TTS is disabled in this open build.")
      )
    )
  override val status: StateFlow<TtsServiceStatus> = _status.asStateFlow()

  override val availableModels: List<TtsModelMetadata> = emptyList()

  override val servedModelIds: Set<String> = setOf(TtsModelIdentifier.ML_KIT)

  override val supportsSpeedControl: Boolean = false

  override val holdsNativeWeights: Boolean = false

  override suspend fun isSupportedOnDevice(): Boolean = false

  override suspend fun checkAvailability(modelId: String): SpeechAvailability =
    SpeechAvailability.Unavailable(SpeechUnavailabilityReason.DEVICE_NOT_SERVED)

  override suspend fun checkModelAvailability(modelId: String): TtsModelAvailability =
    TtsModelAvailability.Unavailable(reason = TtsUnavailabilityReason.UNSUPPORTED_MODEL)

  override fun downloadModel(modelId: String, expectedTotalBytes: Long): Flow<TtsDownloadProgress> =
    flow {
      throw TtsServiceError.EngineUnavailable("ML Kit TTS is disabled in this open build.")
    }

  override suspend fun prepare(config: TtsConfig) {
    throw TtsServiceError.EngineUnavailable("ML Kit TTS is disabled in this open build.")
  }

  override fun synthesize(text: String, config: TtsConfig?): TtsOutput =
    TtsOutput.DirectPlayback(
      flow {
        throw TtsServiceError.EngineUnavailable("ML Kit TTS is disabled in this open build.")
      }
    )

  override fun pause() {}

  override fun resume() {}

  override fun stop() {}

  override fun cancel() {}

  override fun destroy() {}

  companion object {
    const val AICORE_DEV_PREVIEW_GUIDE_URL =
      "https://developers.google.com/ml-kit/genai/aicore-dev-preview"
    val SUPPORTED_LOCALES: List<String> = emptyList()
  }
}
