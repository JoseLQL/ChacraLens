package com.chacralens.app.domain.port

import com.chacralens.app.domain.model.KnowledgeBase

/** Port: curated assistant content bundled with the app (works offline). */
interface KnowledgeBaseSource {
    /** Content in [language] (`en` or `es`; anything else falls back to English). */
    suspend fun load(language: String): KnowledgeBase
}
