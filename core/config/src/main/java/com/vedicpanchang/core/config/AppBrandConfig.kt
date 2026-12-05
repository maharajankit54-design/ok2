package com.vedicpanchang.core.config

/**
 * SINGLE SOURCE OF TRUTH FOR WHITE-LABEL BRANDING.
 *
 * 1-MINUTE REBRANDING GUIDE:
 * Edit the 3 primary constants below (APP_DISPLAY_NAME, BRAND_NAME, EXPERT_NAME)
 * plus WHATSAPP_NUMBER, then swap `app/src/main/res/drawable/ic_brand_logo.xml`
 * and `app/src/main/res/values/brand_config.xml`. Every screen, PDF footer,
 * Share Card watermark, and consultation view updates automatically.
 */
object AppBrandConfig {
    // LINE 1: Change final app name shown inside UI headers & about screen
    const val APP_DISPLAY_NAME: String = "वैदिक पंचांग व साधना"

    // LINE 2: Change brand/sansthan title shown on PDF headers & Share Cards
    const val BRAND_NAME: String = "BRAND_NAME_TBD"

    // LINE 3: Change astrologer / acharya display name
    const val EXPERT_NAME: String = "पं. अंकित शर्मा"

    // Optional contact & consultation fields
    const val WHATSAPP_NUMBER: String = "+91-XXXXXXXXXX"
    const val WHATSAPP_DIGITS_ONLY: String = "910000000000"
    const val CONSULTATION_CITY: String = "गुना (मध्य प्रदेश)"
    const val CONSULTATION_HOURS: String = "प्रातः 10:00 से सायं 7:00 बजे तक (पूर्व समय लेकर)"

    // Dynamic templates used across Share Cards and 5-Page Royal PDF
    fun shareWatermark(): String = "$BRAND_NAME | $EXPERT_NAME"

    fun pdfFooterText(): String = "$BRAND_NAME | $EXPERT_NAME | WhatsApp: $WHATSAPP_NUMBER"

    const val MANDATORY_DISCLAIMER_HINDI: String =
        "अस्वीकरण: यह पंचांग, कुंडली एवं ज्योतिषीय मार्गदर्शन पारंपरिक वैदिक गणना पर आधारित है। " +
        "यह किसी भी प्रकार की चिकित्सीय, कानूनी या वित्तीय सलाह का विकल्प नहीं है, और न ही किसी निश्चित परिणाम की गारंटी देता है।"

    const val DPDP_PRIVACY_SUMMARY_HINDI: String =
        "आपका सारा डेटा (नाम जप संख्या, संकल्प, सहेजी गई कुंडलियाँ और परिवार तिथि डायरी) 100% आपके फ़ोन में ही सुरक्षित रहता है। " +
        "हमारा कोई क्लाउड सर्वर नहीं है और कोई भी व्यक्तिगत या जन्म विवरण इंटरनेट पर नहीं भेजा जाता।"
}
