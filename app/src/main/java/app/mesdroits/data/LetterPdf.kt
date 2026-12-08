package app.mesdroits.data

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/** La lettre en PDF A4, à imprimer pour un envoi en recommandé. */
object LetterPdf {
    fun write(letter: Letter, out: OutputStream) {
        val doc = PdfDocument()
        val w = 595; val h = 842; val m = 64f
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10.5f; typeface = Typeface.SERIF }
        val bold = Paint(body).apply { typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
        val lh = 15f
        var page: PdfDocument.Page? = null
        var y = 0f
        var n = 0
        fun next() {
            page?.let { doc.finishPage(it) }
            n++
            page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, n).create())
            y = m
        }
        fun wrap(s: String, p: Paint): List<String> {
            if (s.isBlank()) return listOf("")
            val out = ArrayList<String>(); var line = ""
            for (word in s.split(' ')) {
                val t = if (line.isEmpty()) word else "$line $word"
                if (p.measureText(t) <= w - 2 * m || line.isEmpty()) line = t else { out += line; line = word }
            }
            out += line
            return out
        }
        try {
            next()
            for (raw in letter.body.lines()) {
                val p = if (raw.startsWith("Objet :")) bold else body
                for (l in wrap(raw, p)) {
                    if (y + lh > h - m) next()
                    y += lh
                    page!!.canvas.drawText(l, m, y, p)
                }
            }
            page?.let { doc.finishPage(it) }
            doc.writeTo(out)
        } finally { doc.close() }
    }
}
