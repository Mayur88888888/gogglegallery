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
import android.graphics.Bitmap
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.markInitializationFailed
import com.google.ai.edge.gallery.runtime.CleanUpListener
import com.google.ai.edge.gallery.runtime.LlmModelHelper
import com.google.ai.edge.gallery.runtime.ResultListener
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.ToolProvider
import kotlinx.coroutines.CoroutineScope

/** Implemented by schema classes to serialize their decoded result as JSON. */
fun interface AICoreGenerableResponse {
  fun toJsonString(): String
}

const val EXTRA_CONTEXT_AICORE_GENERABLE_CLASS = "aicore_generable_class"
const val EXTRA_CONTEXT_EPHEMERAL_INFERENCE = "aicore_ephemeral_inference"

private const val AICORE_DISABLED_MESSAGE =
  "System AICore is disabled in this open build. Please import or select a local model."

/**
 * Local stub replacing the Play-Services / ML Kit GenAI AICore runtime helper.
 */
object AICoreModelHelper : LlmModelHelper {

  override fun initialize(
    context: Context,
    model: Model,
    taskId: String,
    supportImage: Boolean,
    supportAudio: Boolean,
    onDone: (String) -> Unit,
    systemInstruction: Contents?,
    tools: List<ToolProvider>,
    enableConversationConstrainedDecoding: Boolean,
    initialMessages: List<Message>,
    coroutineScope: CoroutineScope?,
    enableResponseFormat: Boolean,
  ) {
    model.markInitializationFailed(AICORE_DISABLED_MESSAGE)
    onDone(AICORE_DISABLED_MESSAGE)
  }

  override suspend fun loadModel(
    context: Context,
    model: Model,
    taskId: String,
    supportImage: Boolean,
    supportAudio: Boolean,
    onProgress: (String) -> Unit,
  ): String {
    model.markInitializationFailed(AICORE_DISABLED_MESSAGE)
    return AICORE_DISABLED_MESSAGE
  }

  fun downloadModel(
    context: Context,
    coroutineScope: CoroutineScope? = null,
    model: Model,
    onProgress: (Long, Long) -> Unit,
    onDone: () -> Unit,
    onError: (String) -> Unit,
  ) {
    onError(AICORE_DISABLED_MESSAGE)
  }

  suspend fun isModelDownloaded(model: Model): Boolean = false

  override fun resetConversation(
    model: Model,
    supportImage: Boolean,
    supportAudio: Boolean,
    systemInstruction: Contents?,
    tools: List<ToolProvider>,
    enableConversationConstrainedDecoding: Boolean,
    initialMessages: List<Message>,
    enableResponseFormat: Boolean,
  ) {}

  override fun resetConversationOrThrow(
    model: Model,
    supportImage: Boolean,
    supportAudio: Boolean,
    systemInstruction: Contents?,
    tools: List<ToolProvider>,
    enableConversationConstrainedDecoding: Boolean,
    initialMessages: List<Message>,
    enableResponseFormat: Boolean,
  ) {
    error(AICORE_DISABLED_MESSAGE)
  }

  override fun cleanUp(model: Model, onDone: () -> Unit) {
    model.instance = null
    onDone()
  }

  override fun stopResponse(model: Model) {}

  override fun runInference(
    model: Model,
    input: String,
    resultListener: ResultListener,
    cleanUpListener: CleanUpListener,
    onError: (message: String) -> Unit,
    images: List<Bitmap>,
    audioClips: List<ByteArray>,
    coroutineScope: CoroutineScope?,
    extraContext: Map<String, String>,
    responseJsonSchema: String?,
  ) {
    onError(AICORE_DISABLED_MESSAGE)
  }
}
