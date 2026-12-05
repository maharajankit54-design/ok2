package com.vedicpanchang.feature.kundali

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.vedicpanchang.core.designsystem.R as DesignR
import com.vedicpanchang.core.astrology.KundaliReport
import com.vedicpanchang.core.astrology.PlanetId
import com.vedicpanchang.core.astrology.PlanetPosition
import com.vedicpanchang.core.config.AppBrandConfig
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * 5-Page A4 Portrait (595 x 842 pt) Royal Ornamental PDF Generator using android.graphics.pdf.PdfDocument.
 * - Running double border (1.5pt #7A1C1C + 2mm [5.67pt] gap + 0.75pt #C59B27) + 4 vector corner motifs on ALL 5 pages.
 * - Every header, footer, and contact box reads dynamically from AppBrandConfig (zero hardcoded branding).
 */
object RoyalKundaliPdfGenerator {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 45f // ~16mm
    private const val GAP_2MM = 5.67f

    private val maroonColor = Color.parseColor("#7A1C1C")
    private val goldColor = Color.parseColor("#C59B27")
    private val ivoryColor = Color.parseColor("#FFFBF2")
    private val charcoalColor = Color.parseColor("#1E1916")
    private val slateColor = Color.parseColor("#5C524B")
    private val highlightBg = Color.parseColor("#FFF6E0")

    fun generate5PagePdf(context: Context, report: KundaliReport): File {
        val doc = PdfDocument()

        fun startRoyalPage(pageNum: Int): Pair<PdfDocument.Page, Canvas> {
            val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create()
            val page = doc.startPage(info)
            val canvas = page.canvas
            drawRunningFrame(canvas, report.nativeName, pageNum)
            return page to canvas
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = maroonColor; textSize = 17f; typeface = devBold
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = charcoalColor; textSize = 11.2f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateColor; textSize = 9.8f
        }

        // ---------------- PAGE 1: शाही मुखपृष्ठ व जन्म पंचांग ----------------
        run {
            val (page, c) = startRoyalPage(1)
            val centerPaint = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = 13f }
            c.drawText("॥ श्री गणेशाय नमः ॥", PAGE_W / 2f, 88f, centerPaint)

            // Vector Kalash / Lotus Diamond Crest
            drawVectorCrest(c, PAGE_W / 2f, 118f, 18f)

            centerPaint.textSize = 24f
            c.drawText("वैदिक जन्मपत्रिका", PAGE_W / 2f, 166f, centerPaint)

            // 2-column gold-bordered Birth Details box
            val boxRect = RectF(MARGIN + 14f, 184f, PAGE_W - MARGIN - 14f, 322f)
            c.drawRect(boxRect, Paint().apply { color = ivoryColor; style = Paint.Style.FILL })
            c.drawRect(boxRect, Paint().apply { color = goldColor; style = Paint.Style.STROKE; strokeWidth = 1.2f })
            var y = 208f
            val details = listOf(
                "जातक का नाम: ${report.nativeName}" to "जन्म वार: ${report.birthPanchang.vaarHi}",
                "जन्म दिनांक: ${report.birthDateTime.toLocalDate()}" to "जन्म समय: ${report.birthDateTime.toLocalTime()}",
                "जन्म स्थान: ${report.city.nameHi}" to "अक्षांश/देशांतर: %.2f°, %.2f°".format(report.city.latitude, report.city.longitude),
                "अयनांश (लाहिड़ी): %.2f°".format(report.ayanamsaDeg) to "लग्न: ${report.lagnaRashiHi}"
            )
            details.forEach { (left, right) ->
                c.drawText(left, MARGIN + 24f, y, bodyPaint)
                c.drawText(right, PAGE_W / 2f + 8f, y, bodyPaint)
                y += 26f
            }

            // Avakahada Chakra & Birth Panchang Table
            y = 360f
            c.drawText("अवकहड़ा चक्र एवं जन्म पंचांग", MARGIN + 16f, y, titlePaint)
            y += 26f
            val av = report.avakahada
            val avRows = listOf(
                "लग्न: ${av.lagnaHi}" to "चंद्र राशि: ${av.rashiHi}",
                "नक्षत्र व चरण: ${av.nakshatraPadaHi}" to "पाया: ${av.payaHi}",
                "वर्ण: ${av.varnaHi}" to "योनि: ${av.yoniHi}",
                "गण: ${av.ganaHi}" to "नाड़ी: ${av.nadiHi}",
                "जन्म तिथि: ${report.birthPanchang.tithi.nameHi}" to "जन्म योग: ${report.birthPanchang.yoga.nameHi}"
            )
            avRows.forEach { (l, r) ->
                c.drawText(l, MARGIN + 20f, y, bodyPaint)
                c.drawText(r, PAGE_W / 2f + 8f, y, bodyPaint)
                y += 24f
            }
            doc.finishPage(page)
        }

        // ---------------- PAGE 2: कुंडली चक्र (D1 + D9) व 6-स्तंभ ग्रह स्पष्ट तालिका ----------------
        run {
            val (page, c) = startRoyalPage(2)
            c.drawText("लग्न कुंडली (D1) एवं नवमांश कुंडली (D9)", MARGIN + 14f, 92f, titlePaint)
            val d1Map = report.planets.groupBy { it.houseFromLagna }
            val d9Map = report.planets.groupBy { ((it.navamshaRashiIndex - report.navamshaLagnaRashiIndex + 12) % 12) + 1 }
            drawPdfNorthIndianChart(c, MARGIN + 14f, 110f, 224f, "लग्न (D1)", report.lagnaRashiIndex, d1Map)
            drawPdfNorthIndianChart(c, PAGE_W - MARGIN - 238f, 110f, 224f, "नवमांश (D9)", report.navamshaLagnaRashiIndex, d9Map)

            var y = 372f
            c.drawText("ग्रह स्पष्ट तालिका", MARGIN + 14f, y, titlePaint)
            y += 22f
            val cols = floatArrayOf(MARGIN + 14f, 125f, 200f, 275f, 402f, 492f)
            val headers = listOf("ग्रह", "राशि", "अंश-कला", "नक्षत्र-पद", "अवस्था", "भाव")
            val headPaint = Paint(bodyPaint).apply { typeface = devBold; color = maroonColor }
            headers.forEachIndexed { i, h -> c.drawText(h, cols[i], y, headPaint) }
            y += 8f
            c.drawLine(MARGIN + 14f, y, PAGE_W - MARGIN - 14f, y, Paint().apply { color = goldColor; strokeWidth = 1f })
            y += 20f

            report.planets.forEach { p ->
                val state = buildString {
                    if (p.isRetrograde) append("वक्री ")
                    if (p.isCombust) append("अस्त ")
                    append(p.dignity.labelHi)
                }.trim()
                val row = listOf(p.planet.hindiName, p.rashiHi, p.formatDms(), "${p.nakshatraHi}-${p.pada}", state, "${p.houseFromLagna}")
                row.forEachIndexed { i, txt -> c.drawText(txt, cols[i], y, bodyPaint) }
                y += 24f
            }
            doc.finishPage(page)
        }

        // ---------------- PAGE 3: विंशोत्तरी दशा (आगामी 5 वर्ष) व शनि साढ़ेसाती/ढैय्या ----------------
        run {
            val (page, c) = startRoyalPage(3)
            c.drawText("विंशोत्तरी दशा एवं शनि साढ़ेसाती / ढैय्या", MARGIN + 14f, 92f, titlePaint)
            val today = LocalDate.now()
            val horizon5Yr = today.plusYears(5)
            val activeMd = report.mahadashas.firstOrNull { !today.isBefore(it.startDate) && !today.isAfter(it.endDate) }
            val activeAd = activeMd?.antardashas?.firstOrNull { !today.isBefore(it.startDate) && !today.isAfter(it.endDate) }

            val cardRect = RectF(MARGIN + 14f, 108f, PAGE_W - MARGIN - 14f, 162f)
            c.drawRect(cardRect, Paint().apply { color = highlightBg })
            c.drawRect(cardRect, Paint().apply { color = goldColor; style = Paint.Style.STROKE })
            c.drawText("वर्तमान सक्रिय दशा: ${activeMd?.lordHi ?: "-"} महादशा / ${activeAd?.lordHi ?: "-"} अंतर्दशा", MARGIN + 24f, 132f, Paint(bodyPaint).apply { typeface = devBold; color = maroonColor })
            c.drawText("अवधि: ${activeAd?.startDate ?: "-"} से ${activeAd?.endDate ?: "-"}", MARGIN + 24f, 150f, bodyPaint)

            // Next 5 Years Mahadasha-Antardasha Schedule Table
            var y = 190f
            c.drawText("आगामी 5 वर्षों की महादशा-अंतर्दशा तालिका (365.2425 दिन/वर्ष)", MARGIN + 14f, y, Paint(bodyPaint).apply { typeface = devBold; color = maroonColor })
            y += 20f
            val upcoming5Yr = report.mahadashas.flatMap { md ->
                md.antardashas.filter { !it.endDate.isBefore(today) && !it.startDate.isAfter(horizon5Yr) }
                    .map { ad -> "${md.lordHi} – ${ad.lordHi}" to "${ad.startDate} से ${ad.endDate}" }
            }.take(10)
            upcoming5Yr.forEach { (pair, span) ->
                c.drawText(pair, MARGIN + 20f, y, bodyPaint)
                c.drawText(span, 240f, y, bodyPaint)
                y += 19f
            }

            y += 20f
            c.drawText("शनि साढ़ेसाती व ढैय्या (वक्री पुनरागमन सहित)", MARGIN + 14f, y, Paint(bodyPaint).apply { typeface = devBold; color = maroonColor })
            y += 20f
            report.sadeSatiPhases.filter { it.endDate.year >= today.year - 2 }.take(12).forEach { s ->
                val re = if (s.isRetrogradeReentry) " (वक्री पुनरागमन)" else ""
                c.drawText("${s.phaseNameHi}$re: ${s.startDate} से ${s.endDate}", MARGIN + 20f, y, mutedPaint)
                y += 18f
            }
            doc.finishPage(page)
        }

        // ---------------- PAGE 4: सरल हिंदी फलित व जीवन मार्गदर्शन ----------------
        run {
            val (page, c) = startRoyalPage(4)
            val moon = report.planets.first { it.planet == PlanetId.MOON }
            c.drawText("सरल हिंदी फलित व जीवन मार्गदर्शन", MARGIN + 14f, 92f, titlePaint)
            var y = 128f
            val sections = listOf(
                "1. मूल स्वभाव (लग्न व चंद्र राशि)" to
                    "आपका जन्म ${report.lagnaRashiHi} लग्न और ${moon.rashiHi} राशि (${moon.nakshatraHi} नक्षत्र) में हुआ है। " +
                    "यह संयोजन आपको व्यावहारिक दृष्टिकोण, आत्म-सम्मान और परिवार के प्रति उत्तरदायित्व की भावना देता है।",
                "2. कार्यक्षेत्र व आजीविका संकेत" to
                    "आपकी कुंडली में दशम भाव और लग्नेश की स्थिति निरंतर परिश्रम, विश्वसनीयता और अनुशासित कार्यशैली से उन्नति का संकेत देती है। " +
                    "जल्दबाज़ी के बजाय योजनाबद्ध निर्णय आपके लिए अधिक फलदायी रहेंगे।",
                "3. वर्तमान दशा व्यावहारिक मार्गदर्शन" to
                    "वर्तमान दशा अवधि में नियमित दिनचर्या, स्पष्ट संवाद और अपने मूल कौशल को निखारने पर ध्यान दें। " +
                    "शुभ चौघड़िया और अनुकूल ताराबल के दिन महत्वपूर्ण निर्णय लेना सहायक रहता है।"
            )
            sections.forEach { (heading, para) ->
                c.drawText(heading, MARGIN + 16f, y, Paint(bodyPaint).apply { typeface = devBold; color = maroonColor })
                y += 22f
                y = drawWrappedText(c, para, MARGIN + 16f, y, PAGE_W - MARGIN * 2 - 32f, bodyPaint, 18f)
                y += 24f
            }
            doc.finishPage(page)
        }

        // ---------------- PAGE 5: सरल वैदिक उपाय, संपर्क व डिस्क्लेमर ----------------
        run {
            val (page, c) = startRoyalPage(5)
            c.drawText("सरल वैदिक उपाय, संपर्क एवं अस्वीकरण", MARGIN + 14f, 92f, titlePaint)
            var y = 130f
            val remedies = listOf(
                "1. प्रातः सूर्योदय के समय स्वच्छ जल सूर्य देव को अर्पित करें और शांत मन से 5 मिनट अपने इष्ट नाम का जप करें।",
                "2. प्रत्येक सप्ताह एक दिन माता-पिता या बड़ों का आशीर्वाद लें और पक्षियों/गाय के लिए जल व अन्न रखें।",
                "3. वाणी में विनम्रता और नियमित सात्विक दिनचर्या बनाए रखें — यही सर्वोत्तम और निःशुल्क वैदिक उपाय है।"
            )
            remedies.forEach { r ->
                y = drawWrappedText(c, r, MARGIN + 16f, y, PAGE_W - MARGIN * 2 - 32f, bodyPaint, 19f)
                y += 16f
            }

            y += 20f
            val contactBox = RectF(MARGIN + 14f, y, PAGE_W - MARGIN - 14f, y + 110f)
            c.drawRect(contactBox, Paint().apply { color = ivoryColor })
            c.drawRect(contactBox, Paint().apply { color = goldColor; style = Paint.Style.STROKE; strokeWidth = 1.2f })
            c.drawText("व्यक्तिगत परामर्श एवं विस्तृत विश्लेषण हेतु संपर्क", MARGIN + 24f, y + 26f, Paint(bodyPaint).apply { typeface = devBold; color = maroonColor })
            c.drawText("${AppBrandConfig.BRAND_NAME} — ${AppBrandConfig.EXPERT_NAME}", MARGIN + 24f, y + 52f, bodyPaint)
            c.drawText("WhatsApp: ${AppBrandConfig.WHATSAPP_NUMBER} • स्थान: ${AppBrandConfig.CONSULTATION_CITY}", MARGIN + 24f, y + 74f, bodyPaint)
            c.drawText("समय: ${AppBrandConfig.CONSULTATION_HOURS}", MARGIN + 24f, y + 94f, mutedPaint)

            y += 140f
            drawWrappedText(c, AppBrandConfig.MANDATORY_DISCLAIMER_HINDI, MARGIN + 16f, y, PAGE_W - MARGIN * 2 - 32f, mutedPaint, 16f)
            doc.finishPage(page)
        }

        val outDir = File(context.cacheDir, "kundali_pdfs").apply { mkdirs() }
        val safeName = report.nativeName.replace(Regex("[^\p{L}\p{N}_-]"), "_").ifBlank { "Kundali" }
        val file = File(outDir, "Janampatrika_${safeName}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun drawRunningFrame(c: Canvas, nativeName: String, pageNum: Int) {
        c.drawColor(Color.WHITE)
        c.drawRect(MARGIN, MARGIN, PAGE_W - MARGIN, PAGE_H - MARGIN, Paint().apply {
            color = maroonColor; style = Paint.Style.STROKE; strokeWidth = 1.5f
        })
        c.drawRect(MARGIN + GAP_2MM, MARGIN + GAP_2MM, PAGE_W - MARGIN - GAP_2MM, PAGE_H - MARGIN - GAP_2MM, Paint().apply {
            color = goldColor; style = Paint.Style.STROKE; strokeWidth = 0.75f
        })
        // 4 Vector Corner Lotus Motifs on EVERY page
        listOf(
            MARGIN + GAP_2MM to MARGIN + GAP_2MM,
            PAGE_W - MARGIN - GAP_2MM to MARGIN + GAP_2MM,
            MARGIN + GAP_2MM to PAGE_H - MARGIN - GAP_2MM,
            PAGE_W - MARGIN - GAP_2MM to PAGE_H - MARGIN - GAP_2MM
        ).forEach { (cx, cy) -> drawVectorCrest(c, cx, cy, 4.5f) }

        val hfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateColor; textSize = 9.5f }
        c.drawText(nativeName, MARGIN + 10f, MARGIN - 8f, hfPaint)
        hfPaint.textAlign = Paint.Align.RIGHT
        c.drawText(AppBrandConfig.BRAND_NAME, PAGE_W - MARGIN - 10f, MARGIN - 8f, hfPaint)

        hfPaint.textAlign = Paint.Align.LEFT
        c.drawText(AppBrandConfig.pdfFooterText(), MARGIN + 10f, PAGE_H - MARGIN + 16f, hfPaint)
        hfPaint.textAlign = Paint.Align.RIGHT
        c.drawText("पृष्ठ $pageNum / 5", PAGE_W - MARGIN - 10f, PAGE_H - MARGIN + 16f, hfPaint)
    }

    private fun drawVectorCrest(c: Canvas, cx: Float, cy: Float, r: Float) {
        val diamond = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.8f, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.8f, cy)
            close()
        }
        c.drawPath(diamond, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldColor; style = Paint.Style.FILL })
        c.drawCircle(cx, cy, r * 0.32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = maroonColor })
    }

    private fun drawPdfNorthIndianChart(
        c: Canvas, x: Float, y: Float, size: Float, title: String,
        lagnaRashi: Int, planetsByHouse: Map<Int, List<PlanetPosition>>
    ) {
        c.drawText(title, x + size / 2f, y - 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = maroonColor; textSize = 11f; textAlign = Paint.Align.CENTER; typeface = devBold
        })
        c.drawRect(x, y, x + size, y + size, Paint().apply { color = ivoryColor })
        c.drawRect(x, y, x + size, y + size, Paint().apply { color = maroonColor; style = Paint.Style.STROKE; strokeWidth = 1.6f })
        c.drawRect(x + 3.5f, y + 3.5f, x + size - 3.5f, y + size - 3.5f, Paint().apply { color = goldColor; style = Paint.Style.STROKE; strokeWidth = 0.8f })

        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8C6D46"); strokeWidth = 0.9f }
        c.drawLine(x, y, x + size, y + size, lp)
        c.drawLine(x + size, y, x, y + size, lp)
        c.drawLine(x + size / 2f, y, x + size, y + size / 2f, lp)
        c.drawLine(x + size, y + size / 2f, x + size / 2f, y + size, lp)
        c.drawLine(x + size / 2f, y + size, x, y + size / 2f, lp)
        c.drawLine(x, y + size / 2f, x + size / 2f, y, lp)

        val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = maroonColor; textSize = 8.2f; textAlign = Paint.Align.CENTER; typeface = devBold }
        val pp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = charcoalColor; textAlign = Paint.Align.CENTER; typeface = devRegular }
        for (h in 1..12) {
            val rNum = ((lagnaRashi + h - 2) % 12) + 1
            val (rx, ry) = rashiVertexNormalized(h)
            c.drawText(rNum.toString(), x + rx * size, y + ry * size + 3f, rp)
            val plist = planetsByHouse[h].orEmpty()
            if (plist.isNotEmpty()) {
                val (cx, cy) = houseCentroidNormalized(h)
                val isVert = h in setOf(3, 5, 9, 11)
                val cols = when {
                    plist.size <= 2 -> if (isVert) 1 else plist.size
                    plist.size <= 4 -> 2
                    else -> if (isVert) 2 else 3
                }
                pp.textSize = if (plist.size >= 5) 7.0f else if (plist.size >= 3) 7.8f else 8.4f
                val rows = (plist.size + cols - 1) / cols
                val colGap = size * if (isVert) 0.052f else 0.072f
                val rowGap = size * if (isVert) 0.068f else 0.052f
                plist.forEachIndexed { idx, p ->
                    val r = idx / cols
                    val col = idx % cols
                    val px = x + cx * size + (col - (cols - 1) / 2f) * colGap
                    val py = y + cy * size + (r - (rows - 1) / 2f) * rowGap + 2.8f
                    c.drawText(p.shortChartLabel(), px, py, pp)
                }
            }
        }
    }

    private fun drawWrappedText(c: Canvas, text: String, x: Float, startY: Float, maxW: Float, paint: Paint, lineH: Float): Float {
        var y = startY
        var line = ""
        text.split(" ").forEach { word ->
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) > maxW) {
                c.drawText(line, x, y, paint)
                y += lineH
                line = word
            } else {
                line = test
            }
        }
        if (line.isNotEmpty()) {
            c.drawText(line, x, y, paint)
            y += lineH
        }
        return y
    }
}
