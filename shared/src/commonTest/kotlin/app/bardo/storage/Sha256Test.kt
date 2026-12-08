package app.bardo.storage

import kotlin.test.Test
import kotlin.test.assertEquals

/** The official SHA-256 examples (FIPS 180-2), on the computer, the iPhone simulator and the browser. */
class Sha256Test {

    @Test
    fun emptyText() = assertEquals(
        "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
        Sha256.hex(""),
    )

    @Test
    fun abc() = assertEquals(
        "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
        Sha256.hex("abc"),
    )

    @Test
    fun twoBlocks() = assertEquals(
        "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1",
        Sha256.hex("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"),
    )
}
