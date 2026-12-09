package com.thodu.familyassist.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiParserTest {

    @Test
    fun parsesStaticShopQrWithoutAmount() {
        val p = UpiParser.parse("upi://pay?pa=srilakshmi@okaxis&pn=Sri%20Lakshmi%20General%20Store&cu=INR")
        assertNotNull(p)
        assertEquals("srilakshmi@okaxis", p!!.vpa)
        assertEquals("Sri Lakshmi General Store", p.name)
        assertNull(p.amount)
    }

    @Test
    fun parsesDynamicQrWithAmountAndPlusSigns() {
        val p = UpiParser.parse("upi://pay?pa=9876543210@ybl&pn=Ravi+Kirana&am=350&tn=Bill%20123&tr=ABC1")
        assertNotNull(p)
        assertEquals("Ravi Kirana", p!!.name)
        assertEquals("350.00", p.amount)
        assertEquals("Bill 123", p.note)
    }

    @Test
    fun rejectsNonUpiAndBadVpa() {
        assertNull(UpiParser.parse("https://example.com"))
        assertNull(UpiParser.parse("upi://pay?pn=NoVpa"))
        assertNull(UpiParser.parse("upi://pay?pa=not-a-vpa&pn=X"))
        assertNull(UpiParser.parse(""))
    }

    @Test
    fun invalidAmountInQrIsTreatedAsMissing() {
        val p = UpiParser.parse("upi://pay?pa=shop@okicici&pn=Shop&am=abc")
        assertNotNull(p)
        assertNull(p!!.amount)
        val zero = UpiParser.parse("upi://pay?pa=shop@okicici&pn=Shop&am=0")
        assertNull(zero!!.amount)
    }

    @Test
    fun buildPayUriKeepsOriginalParamsAndSetsAmount() {
        val raw = "upi://pay?pa=shop@okicici&pn=My%20Shop&mc=5411&tr=T123&am=1.00&cu=INR"
        val uri = UpiParser.buildPayUri(raw, "shop@okicici", "My Shop", "350.00", "")
        val params = UpiParser.queryParams(uri)!!.toMap()
        assertEquals("shop@okicici", params["pa"])
        assertEquals("My Shop", params["pn"])
        assertEquals("5411", params["mc"])
        assertEquals("T123", params["tr"])
        assertEquals("350.00", params["am"])
        assertEquals("INR", params["cu"])
        // amount appears exactly once
        assertEquals(1, uri.split("am=").size - 1)
    }

    @Test
    fun buildPayUriWorksWithoutOriginal() {
        val uri = UpiParser.buildPayUri("", "a.b@upi", "Ram & Sons", "10.50", "")
        val params = UpiParser.queryParams(uri)!!.toMap()
        assertEquals("a.b@upi", params["pa"])
        assertEquals("Ram & Sons", params["pn"])
        assertEquals("10.50", params["am"])
    }

    @Test
    fun keypadBuildsValidAmounts() {
        var s = ""
        for (k in listOf("3", "5", "0")) s = AmountInput.apply(s, k)
        assertEquals("350", s)
        assertTrue(AmountInput.isValid(s))
        assertEquals("350.00", AmountInput.normalize(s))

        s = AmountInput.apply(s, ".")
        s = AmountInput.apply(s, "5")
        assertEquals("350.5", s)
        assertEquals("350.50", AmountInput.normalize(s))
        s = AmountInput.apply(s, "7")
        s = AmountInput.apply(s, "9") // third decimal ignored
        assertEquals("350.57", s)
    }

    @Test
    fun normalizeOrNullNeverThrows() {
        assertEquals(null, AmountInput.normalizeOrNull(""))
        assertEquals(null, AmountInput.normalizeOrNull("0."))
        assertEquals(null, AmountInput.normalizeOrNull("0"))
        assertEquals("350.00", AmountInput.normalizeOrNull("350."))
        assertEquals("12.50", AmountInput.normalizeOrNull("12.5"))
    }

    @Test
    fun keypadEdgeCases() {
        assertEquals("0.", AmountInput.apply("", "."))
        assertEquals("1.5", AmountInput.apply("1.5", "."))
        assertEquals("5", AmountInput.apply("0", "5"))
        assertEquals("", AmountInput.apply("7", "⌫"))
        assertEquals("", AmountInput.apply("", "⌫"))
        // more than 6 integer digits is refused
        assertEquals("123456", AmountInput.apply("123456", "7"))
        assertFalse(AmountInput.isValid(""))
        assertFalse(AmountInput.isValid("0"))
        assertFalse(AmountInput.isValid("350."))
        assertFalse(AmountInput.isValid("100000.01"))
        assertTrue(AmountInput.isValid("100000"))
    }
}
