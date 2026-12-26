package com.example.messages.data.otp

import org.junit.Assert.*
import org.junit.Test

class DeliveryOtpPolicyTest {
    @Test fun deliveryAndPickupCodesSurviveFourDayDelay() {
        for (message in listOf(
            "Your delivery code is 012345. Share with the delivery agent only.",
            "Use OTP 1942 when your parcel arrives.",
            "Your cylinder DAC is 654321.",
            "DAC: 654321",
            "Your pickup PIN is 0932.",
            "The courier will arrive tomorrow. OTP: 234567",
        )) {
            assertTrue(message, DeliveryOtpPolicy.protectsOriginal(message))
            assertEquals(7L * 86_400_000, DeliveryOtpPolicy.retentionMs(message))
            assertNotNull(message, OtpDetector.detect(message))
        }
    }

    @Test fun ordinaryBankLoginAndPromoKeepUsualRetention() {
        for (message in listOf(
            "Your bank login OTP is 1234.",
            "678901 is your verification code.",
            "Your parcel has been delivered. Thank you!",
            "Your courier will arrive tomorrow.",
        )) {
            assertFalse(message, DeliveryOtpPolicy.protectsOriginal(message))
            assertEquals(86_400_000L, DeliveryOtpPolicy.retentionMs(message))
        }
    }

    @Test fun deliveryPinLeadingZeroPreservedAndNoParcelTrackingNumberMistakenForCode() {
        assertEquals("0932", OtpDetector.detect("Your pickup PIN is 0932."))
        assertNull(OtpDetector.detect("Your parcel tracking number is 0932."))
    }
}
