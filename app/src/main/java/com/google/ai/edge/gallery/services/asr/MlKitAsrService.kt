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

package com.google.ai.edge.gallery.services.asr

import android.content.Context
import com.google.ai.edge.gallery.data.supplementary.SpeechAvailability
import com.google.ai.edge.gallery.data.supplementary.SpeechUnavailabilityReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

/**
 * [AsrService] stub when Play-Services ML Kit GenAI Speech Recognition is disabled.
 */
class MlKitAsrService(
  private val context: Context,
  override val engineType: AsrEngineType = AsrEngineType.MLKIT_BASIC,
) : AsrService {

  override val activeModel: AsrModelMetadata
    get() =
      if (engineType == AsrEngineType.MLKIT_ADVANCED) {
        AsrModelRegistry.mlKitAdvancedModel()
      } else {
        AsrModelRegistry.mlKitBasicModel()
      }

  override val availableModels: List<AsrModelMetadata>
    get() = listOf(activeModel)

  private val _status = MutableStateFlow<AsrServiceStatus>(AsrServiceStatus.Unavailable)
  override val status: StateFlow<AsrServiceStatus> = _status.asStateFlow()

  override val unavailabilityReason: AsrUnavailabilityReason =
    AsrUnavailabilityReason.UNSUPPORTED_DEVICE

  private val _currentAmplitude = MutableStateFlow(0f)
  override val currentAmplitude: StateFlow<Float> = _currentAmplitude.asStateFlow()

  override suspend fun checkStatus(): AsrServiceStatus = AsrServiceStatus.Unavailable

  override suspend fun checkAvailability(modelId: String): SpeechAvailability =
    SpeechAvailability.Unavailable(SpeechUnavailabilityReason.DEVICE_NOT_SERVED)

  override fun download(): Flow<AsrServiceStatus> = flow { emit(AsrServiceStatus.Unavailable) }

  override suspend fun checkLanguageStatus(languageCode: String): AsrServiceStatus =
    AsrServiceStatus.Unavailable

  override suspend fun checkLanguageAvailability(
    modelId: String,
    languageCode: String,
  ): SpeechAvailability =
    SpeechAvailability.Unavailable(SpeechUnavailabilityReason.DEVICE_NOT_SERVED)

  override fun downloadLanguage(languageCode: String): Flow<AsrServiceStatus> = flow {
    emit(AsrServiceStatus.Unavailable)
  }

  override suspend fun prepare(config: AsrPreparationConfig) {
    throw AsrServiceError.HardwareNotSupported()
  }

  override fun startRecording(options: AsrRecordingOptions): Flow<String> = flow {
    throw AsrServiceError.HardwareNotSupported()
  }

  override suspend fun stopRecording() {}

  override suspend fun cancelRecording() {}

  override fun release() {}

  companion object {
    const val AICORE_DEV_PREVIEW_GUIDE_URL =
      "https://developers.google.com/ml-kit/genai/aicore-dev-preview"
    const val BASIC_MODEL_SIZE_BYTES: Long = AsrModelRegistry.MLKIT_BASIC_MODEL_SIZE_BYTES
    const val ADVANCED_MODEL_SIZE_BYTES: Long = AsrModelRegistry.MLKIT_ADVANCED_MODEL_SIZE_BYTES
  }
}
