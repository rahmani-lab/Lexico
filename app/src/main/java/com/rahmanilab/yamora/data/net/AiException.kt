package com.rahmanilab.yamora.data.net

import com.rahmanilab.yamora.domain.model.AiProvider

/**
 * A failed AI request, tagged with the provider and model that were used so error messages can say
 * exactly what to change ("model X on Groq was rejected"). The original failure is the [cause].
 */
class AiException(
    val provider: AiProvider,
    val model: String,
    cause: Throwable
) : RuntimeException("${provider.displayName} / $model: ${cause.message}", cause)
