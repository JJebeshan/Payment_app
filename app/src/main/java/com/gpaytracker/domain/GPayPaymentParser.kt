package com.gpaytracker.domain

import java.util.Locale

data class ParsedPayment(
    val amount: Double,
    val merchant: String,
    val rawText: String
)

/**
 * Strictly parses Google Pay India (`com.google.android.apps.nbu.paisa.user`) debit/payment
 * notifications while rejecting promotional, cashback, credit, failed, and reminder alerts.
 */
object GPayPaymentParser {

    const val GPAY_PACKAGE_NAME = "com.google.android.apps.nbu.paisa.user"

    private const val CURRENCY_GROUP = """(?:₹|Rs\.?|INR)\s*"""
    private const val AMOUNT_GROUP = """([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""

    // Patterns explicitly matching outgoing payment / debit messages.
    private val PAYMENT_PATTERNS: List<Regex> = listOf(
        // "Paid ₹250 to Swiggy", "You paid Rs. 1,200.50 to Uber India", "Sent INR 500 to Rahul"
        Regex(
            pattern = """\b(?:you\s+)?(?:paid|sent)\s+$CURRENCY_GROUP$AMOUNT_GROUP\s+to\s+([^\n.,;|]+)""",
            option = RegexOption.IGNORE_CASE
        ),
        // "Payment of ₹450 to BigBasket successful"
        Regex(
            pattern = """\bpayment\s+of\s+$CURRENCY_GROUP$AMOUNT_GROUP\s+to\s+([^\n.,;|]+)""",
            option = RegexOption.IGNORE_CASE
        ),
        // "You paid Swiggy ₹250" or "Paid Chai Point Rs. 60"
        Regex(
            pattern = """\b(?:you\s+)?(?:paid|sent)\s+([^\n.,;|]+?)\s+$CURRENCY_GROUP$AMOUNT_GROUP(?:\b|$)""",
            option = RegexOption.IGNORE_CASE
        ),
        // "₹320 paid to Metro Rail", "Rs. 150.00 sent to Ramesh"
        Regex(
            pattern = """$CURRENCY_GROUP$AMOUNT_GROUP\s+(?:paid|sent|transferred)\s+to\s+([^\n.,;|]+)""",
            option = RegexOption.IGNORE_CASE
        ),
        // "Debited ₹499 for Netflix India" / "₹499 debited towards Electricity Bill"
        Regex(
            pattern = """\bdebited\s+(?:with\s+)?$CURRENCY_GROUP$AMOUNT_GROUP\s+(?:to|for|towards|at)\s+([^\n.,;|]+)""",
            option = RegexOption.IGNORE_CASE
        ),
        Regex(
            pattern = """$CURRENCY_GROUP$AMOUNT_GROUP\s+(?:was\s+)?debited\s+(?:to|for|towards|at)\s+([^\n.,;|]+)""",
            option = RegexOption.IGNORE_CASE
        ),
        // Fallback when title is merchant name and body is "Paid ₹250" or "You paid ₹250"
        Regex(
            pattern = """\b(?:you\s+)?(?:paid|sent)\s+$CURRENCY_GROUP$AMOUNT_GROUP\b""",
            option = RegexOption.IGNORE_CASE
        )
    )

    // Phrases indicating non-debit, incoming, promotional, or failed notifications.
    private val NON_PAYMENT_KEYWORDS = Regex(
        pattern = listOf(
            """\breceived\b""",
            """\bcredited\b""",
            """\bpaid\s+you\b""",
            """\bsent\s+you\b""",
            """\brefund(?:ed)?\b""",
            """\bscratch\s*card\b""",
            """\bcashback\b""",
            """\breward(?:s)?\b""",
            """\bwin\s+up\s+to\b""",
            """\bget\s+up\s+to\b""",
            """\bearn\s+(?:₹|rs\.?|inr)\b""",
            """\byou\s+won\b""",
            """\bflat\s+(?:₹|rs\.?|inr)\b""",
            """\b\d+%\s*off\b""",
            """\boffer(?:s)?\b""",
            """\bcoupon(?:s)?\b""",
            """\bvoucher(?:s)?\b""",
            """\bdiscount(?:s)?\b""",
            """\brefer\b""",
            """\binvite\s+friends\b""",
            """\bunlock\b""",
            """\brequested\b""",
            """\brequest\s+from\b""",
            """\bcollect\s+request\b""",
            """\bpayment\s+failed\b""",
            """\bfailed\s+to\s+pay\b""",
            """\bfailed\b""",
            """\bunsuccessful\b""",
            """\bnot\s+completed\b""",
            """\bdeclined\b""",
            """\bcancel+ed\b""",
            """\bexpired\b""",
            """\bbill\s+due\b""",
            """\bdue\s+(?:on|soon|today|tomorrow)\b""",
            """\bremind(?:er)?\b""",
            """\bautopay\s+mandate\b""",
            """\bset\s+up\s+autopay\b""",
            """\bverify\s+your\b""",
            """\botp\b"""
        ).joinToString("|"),
        option = RegexOption.IGNORE_CASE
    )

    private val MERCHANT_TRAILING_NOISE = Regex(
        pattern = """\s*(?:\b(?:successful(?:ly)?|completed|confirmed|via\s+upi|using\s+upi|from\s+your.*|on\s+google\s+pay|upi\s+ref.*|ref\.?\s*no.*|txn\s*id.*)\b).*$""",
        option = RegexOption.IGNORE_CASE
    )

    private val GENERIC_TITLES = setOf("google pay", "gpay", "payment", "transaction", "upi payment")

    fun parse(
        title: String?,
        text: String?,
        bigText: String? = null,
        subText: String? = null
    ): ParsedPayment? {
        val cleanTitle = title?.trim().orEmpty()
        val cleanBody = bigText?.trim()?.takeIf { it.isNotEmpty() } ?: text?.trim().orEmpty()
        val cleanSub = subText?.trim().orEmpty()

        val rawParts = listOf(cleanTitle, cleanBody, cleanSub).filter { it.isNotEmpty() }
        if (rawParts.isEmpty()) return null

        val combined = listOf(cleanTitle, cleanBody)
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (NON_PAYMENT_KEYWORDS.containsMatchIn(combined)) {
            return null
        }

        // Try matching the combined text first, then body alone, then title alone.
        val candidates = listOf(combined, cleanBody, cleanTitle).filter { it.isNotEmpty() }.distinct()
        for (candidate in candidates) {
            val match = matchCandidate(candidate, fallbackTitle = cleanTitle)
            if (match != null) {
                val rawDisplay = if (cleanBody.isNotEmpty() && !cleanBody.equals(cleanTitle, ignoreCase = true)) {
                    if (cleanTitle.isNotEmpty() && cleanTitle.lowercase(Locale.ROOT) !in GENERIC_TITLES) {
                        "$cleanTitle — $cleanBody"
                    } else {
                        cleanBody
                    }
                } else {
                    cleanTitle.ifEmpty { combined }
                }
                return match.copy(rawText = rawDisplay)
            }
        }
        return null
    }

    private fun matchCandidate(candidate: String, fallbackTitle: String): ParsedPayment? {
        for (index in PAYMENT_PATTERNS.indices) {
            val pattern = PAYMENT_PATTERNS[index]
            val result = pattern.find(candidate) ?: continue

            val (amountRaw, merchantRaw) = when (index) {
                // "You paid Swiggy ₹250" has merchant first, amount second.
                2 -> result.groupValues[2] to result.groupValues[1]
                // Fallback "Paid ₹250" with no inline merchant -> use title if non-generic.
                6 -> {
                    val titleMerchant = fallbackTitle
                        .takeIf { it.isNotEmpty() && it.lowercase(Locale.ROOT) !in GENERIC_TITLES }
                        ?: continue
                    result.groupValues[1] to titleMerchant
                }
                else -> result.groupValues[1] to result.groupValues[2]
            }

            val amount = parseAmount(amountRaw) ?: continue
            val merchant = cleanMerchant(merchantRaw)
            if (merchant.isEmpty()) continue

            return ParsedPayment(
                amount = amount,
                merchant = merchant,
                rawText = candidate
            )
        }
        return null
    }

    private fun parseAmount(raw: String): Double? {
        val normalized = raw.replace(",", "").trim()
        val value = normalized.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() && it > 0.0 }
    }

    private fun cleanMerchant(raw: String): String {
        val withoutNoise = raw
            .replace(MERCHANT_TRAILING_NOISE, "")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '.', ',', '-', ':', ';', '|', '"', '\'')

        // Reject accidental capture of generic words like "your" or "bank".
        val lower = withoutNoise.lowercase(Locale.ROOT)
        if (lower in setOf("to", "for", "from", "your", "upi", "bank", "account")) {
            return ""
        }
        return withoutNoise
    }
}
