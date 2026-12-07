package com.example.pawlyapp.ui.dogids.homeDogids.data

import com.example.pawlyapp.ui.dogids.homeDogids.model.DogIdPublicLink
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

internal object DogIdQr {
    // A white margin of four modules helps cameras read the printed plate.
    private val hints = mapOf(
        EncodeHintType.MARGIN to 4,
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.Q
    )

    fun encode(link: DogIdPublicLink): BitMatrix =
        QRCodeWriter().encode(link.url.toString(), BarcodeFormat.QR_CODE, 1024, 1024, hints)
}
