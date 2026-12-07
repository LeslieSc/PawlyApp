package com.example.pawlyapp.ui.dogids

import com.example.pawlyapp.ui.dogids.homeDogids.data.DogIdQr
import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPublicLink
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DogIdQrTest {
    private val publicId = "550e8400-e29b-41d4-a716-446655440000"
    private val publicUrl = "https://pawly.example/p/$publicId"

    @Test
    fun qrRoundTripContainsOnlyThePublicUrl() {
        val link = checkNotNull(DogIdPublicLink.parse(publicUrl))
        assertEquals(publicId, link.publicId.toString())
        val matrix = DogIdQr.encode(link)
        val pixels = IntArray(matrix.width * matrix.height) { index ->
            if (matrix[index % matrix.width, index / matrix.width]) 0xff000000.toInt() else 0xffffffff.toInt()
        }
        val source = RGBLuminanceSource(matrix.width, matrix.height, pixels)
        val result = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)))
        assertEquals(publicUrl, result.text)
    }

    @Test
    fun rejectsUrlsWithPrivateDataAndNonPublicIdentifiers() {
        listOf(
            "http://pawly.example/p/$publicId",
            "https://owner:password@pawly.example/p/$publicId",
            "$publicUrl?token=private",
            "$publicUrl#private",
            "https://pawly.example/p/23",
            "https://pawly.example/p/550e8400-e29b-11d4-a716-446655440000",
            "https://pawly.example/p/1-1-4000-8000-1",
            "https://pawly.example/api/p/$publicId"
        ).forEach { assertNull(it, DogIdPublicLink.parse(it)) }
    }
}
