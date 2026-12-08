package app.mesdroits

import app.mesdroits.data.Channel
import app.mesdroits.data.Identity
import app.mesdroits.data.Letters
import app.mesdroits.data.Request
import app.mesdroits.data.Right
import app.mesdroits.data.Status
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LettersTest {
    private val me = Identity("Camille", "Martin", "3 rue des Lilas\n75011 Paris", "camille@example.org")
    private val day = LocalDate.of(2026, 12, 8)
    private fun req(right: Right, details: String = "") = Request("1", right, "Boutique Exemple", "dpo@exemple.fr", "CL-42", details, day)

    @Test fun everyRightCitesItsArticleAndTheDeadline() {
        for (r in Right.entries) {
            val l = Letters.request(req(r, "détail"), me, day)
            assertTrue(r.name, l.subject.contains(r.article.removePrefix("article ").substringBefore('.')))
            assertTrue(l.body.contains("Objet : ${l.subject}"))
            assertTrue(l.body.contains("article 12.3"))
            assertTrue(l.body.contains("Camille Martin"))
            assertTrue(l.body.contains("CL-42"))
            assertTrue(l.body.contains("8 décembre 2026"))
            assertFalse(l.body.contains("[prénom nom]"))
        }
    }

    @Test fun missingIdentityLeavesBlanks() {
        val l = Letters.request(req(Right.ACCESS), Identity(), day)
        assertTrue(l.body.contains("[prénom nom]"))
        assertFalse(Identity().complete)
        assertTrue(me.complete)
    }

    @Test fun deadlinesAndJson() {
        val r = req(Right.ERASURE).copy(status = Status.SENT, sent = LocalDate.of(2026, 1, 31), channel = Channel.EMAIL)
        assertEquals(LocalDate.of(2026, 2, 28), r.deadline)
        assertEquals(LocalDate.of(2026, 4, 30), r.copy(extended = true).deadline)
        assertTrue(r.overdue(LocalDate.of(2026, 3, 1)))
        assertFalse(r.overdue(LocalDate.of(2026, 2, 28)))
        assertNull(req(Right.ERASURE).daysLeft(day))
        val back = Request.listFromJson(Request.listToJson(listOf(r)))
        assertEquals(listOf(r), back)
    }

    @Test fun reminderAndComplaintQuoteTheFirstRequest() {
        val r = req(Right.OBJECTION).copy(status = Status.SENT, sent = LocalDate.of(2026, 10, 1), channel = Channel.POST)
        val rem = Letters.reminder(r, me, day)
        assertTrue(rem.subject.startsWith("Relance"))
        assertTrue(rem.body.contains("1 octobre 2026"))
        assertTrue(rem.body.contains("CNIL"))
        assertTrue(rem.body.contains(Letters.request(r, me, r.sent!!).body))
        val c = Letters.complaint(r, me, day)
        assertTrue(c.contains("Boutique Exemple") && c.contains("article 21") && c.contains("1 novembre 2026"))
    }
}
