package com.ofekpintok.bitecoach.core.common

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

public fun interface IdGenerator {
    public fun newId(): String
}

@OptIn(ExperimentalUuidApi::class)
internal object UuidIdGenerator : IdGenerator {
    override fun newId(): String = Uuid.random().toString()
}
