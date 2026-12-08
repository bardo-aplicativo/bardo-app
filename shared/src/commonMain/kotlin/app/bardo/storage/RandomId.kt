package app.bardo.storage

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** A new random id (UUID), like java.util.UUID.randomUUID().toString(), on every system. */
@OptIn(ExperimentalUuidApi::class)
fun newRandomId(): String = Uuid.random().toString()
