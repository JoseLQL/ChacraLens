package com.chacralens.app.domain.port

/** Port: current time and ids, replaceable in tests. */
interface IdTimeSource {
    fun nowMillis(): Long
    fun newId(): String
}
