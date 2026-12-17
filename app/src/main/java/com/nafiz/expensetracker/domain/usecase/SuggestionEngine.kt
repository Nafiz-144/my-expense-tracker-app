package com.nafiz.expensetracker.domain.usecase

import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.common.DateUtils
import com.nafiz.expensetracker.domain.model.Category
import com.nafiz.expensetracker.domain.model.CategorySuggestionItem
import com.nafiz.expensetracker.domain.model.FrequentTemplate
import com.nafiz.expensetracker.domain.model.InsightTone
import com.nafiz.expensetracker.domain.model.OfflineInsight
import com.nafiz.expensetracker.domain.model.PaymentMethod
import com.nafiz.expensetracker.domain.model.SmartTransactionSuggestion
import com.nafiz.expensetracker.domain.model.SuggestionSource
import com.nafiz.expensetracker.domain.model.TransactionType
import com.nafiz.expensetracker.domain.model.TransactionWithCategory
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

class SuggestionEngine @Inject constructor() {

    companion object {
        val CATEGORY_DEFAULT_SUGGESTIONS: Map<String, List<String>> = mapOf(
            "cat-exp-shopping" to listOf("Shirt", "T-Shirt", "Pant", "Shoes", "Watch", "Bag", "Accessories"),
            "cat-exp-food" to listOf("Breakfast", "Lunch", "Dinner", "Snacks", "Restaurant", "Coffee"),
            "cat-exp-transport" to listOf("Bus", "CNG", "Rickshaw", "Uber", "Fuel", "Train"),
            "cat-exp-education" to listOf("Books", "Stationery", "Course", "Exam Fee"),
            "cat-exp-internet" to listOf("Broadband", "Mobile Data", "Internet Bill"),
            "cat-exp-medical" to listOf("Medicine", "Doctor", "Medical Test", "Hospital"),
            "cat-exp-mobile" to listOf("Mobile Recharge", "Data Pack", "Talktime"),
            "cat-exp-electricity" to listOf("Electricity Bill", "DESCO Prepaid", "DPDC Bill"),
            "cat-exp-rent" to listOf("House Rent", "Service Charge", "Garage Rent"),
            "cat-exp-entertainment" to listOf("Movie", "Streaming", "Outing", "Games"),
            "cat-exp-personal" to listOf("Haircut", "Skincare", "Laundry", "Gym"),
            "cat-exp-travel" to listOf("Hotel", "Bus Ticket", "Air Ticket", "Tour"),
            "cat-exp-other" to listOf("Gift", "Donation", "Repair", "Misc"),
            "cat-inc-salary" to listOf("Monthly Salary", "Bonus", "Overtime"),
            "cat-inc-freelancing" to listOf("Client Project", "Upwork Payout", "Fiverr Order"),
            "cat-inc-business" to listOf("Sales Revenue", "Profit Share", "Commission"),
            "cat-inc-gift" to listOf("Family Gift", "Cash Gift", "Eidi"),
            "cat-inc-other" to listOf("Refund", "Cashback", "Side Income")
        )

        private data class KeywordRule(
            val keywords: List<String>,
            val type: TransactionType,
            val categoryId: String,
            val paymentMethod: PaymentMethod? = null
        )

        private val KEYWORD_RULES = listOf(
            KeywordRule(
                listOf("lunch", "dinner", "breakfast", "bazar", "grocery", "foodpanda", "tea", "coffee", "snacks", "restaurant"),
                TransactionType.EXPENSE,
                "cat-exp-food"
            ),
            KeywordRule(
                listOf("uber", "pathao", "cng", "rickshaw", "bus", "metro", "train", "fuel"),
                TransactionType.EXPENSE,
                "cat-exp-transport"
            ),
            KeywordRule(
                listOf("wifi", "internet", "broadband", "mobile data"),
                TransactionType.EXPENSE,
                "cat-exp-internet"
            ),
            KeywordRule(
                listOf("recharge", "flexiload", "gp", "robi", "banglalink", "airtel"),
                TransactionType.EXPENSE,
                "cat-exp-mobile",
                PaymentMethod.BKASH
            ),
            KeywordRule(
                listOf("electricity", "desco", "nesco", "dpdc", "power bill"),
                TransactionType.EXPENSE,
                "cat-exp-electricity"
            ),
            KeywordRule(
                listOf("rent", "house rent", "flat"),
                TransactionType.EXPENSE,
                "cat-exp-rent"
            ),
            KeywordRule(
                listOf("medicine", "pharmacy", "doctor", "hospital", "medical test"),
                TransactionType.EXPENSE,
                "cat-exp-medical"
            ),
            KeywordRule(
                listOf("books", "stationery", "course", "exam fee", "tuition"),
                TransactionType.EXPENSE,
                "cat-exp-education"
            ),
            KeywordRule(
                listOf("shirt", "t-shirt", "pant", "shoes", "watch", "bag", "accessories"),
                TransactionType.EXPENSE,
                "cat-exp-shopping"
            ),
            KeywordRule(
                listOf("movie", "cineplex", "netflix", "spotify", "game"),
                TransactionType.EXPENSE,
                "cat-exp-entertainment"
            ),
            KeywordRule(
                listOf("salary", "payroll", "bonus"),
                TransactionType.INCOME,
                "cat-inc-salary",
                PaymentMethod.BANK
            ),
            KeywordRule(
                listOf("freelance", "upwork", "fiverr", "client"),
                TransactionType.INCOME,
                "cat-inc-freelancing"
            )
        )
    }

    /**
     * Rank suggestions for a selected category:
     * 1. Frequently used items (count DESC)
     * 2. Recently used items (lastUsedDate DESC)
     * 3. Category default suggestions
     * Deduplicates case-insensitively, excludes ignored suggestions, and filters by query.
     */
    fun getRankedCategorySuggestions(
        categoryId: String,
        categoryName: String?,
        type: TransactionType,
        query: String,
        history: List<TransactionWithCategory>,
        ignoredSuggestions: Set<String> = emptySet(),
        limit: Int = 12
    ): List<CategorySuggestionItem> {
        val normalizedQuery = query.trim().lowercase()
        val seen = mutableSetOf<String>()

        data class Bucket(
            var title: String,
            var count: Int,
            var lastUsedDate: String,
            var amountPaisa: Long,
            var paymentMethod: PaymentMethod
        )

        val buckets = linkedMapOf<String, Bucket>()
        for (tx in history) {
            if (tx.type != type || tx.categoryId != categoryId) continue
            val cleanTitle = tx.title.trim()
            if (cleanTitle.isEmpty()) continue
            val key = cleanTitle.lowercase()
            if (ignoredSuggestions.contains(key)) continue

            val existing = buckets[key]
            if (existing != null) {
                existing.count += 1
                if (tx.transactionDate > existing.lastUsedDate) {
                    existing.lastUsedDate = tx.transactionDate
                    existing.amountPaisa = tx.amountPaisa
                    existing.paymentMethod = tx.paymentMethod
                    existing.title = cleanTitle
                }
            } else {
                buckets[key] = Bucket(
                    title = cleanTitle,
                    count = 1,
                    lastUsedDate = tx.transactionDate,
                    amountPaisa = tx.amountPaisa,
                    paymentMethod = tx.paymentMethod
                )
            }
        }

        val rankedHistory = buckets.values
            .sortedWith(compareByDescending<Bucket> { it.count }.thenByDescending { it.lastUsedDate })
            .map { entry ->
                seen.add(entry.title.lowercase())
                CategorySuggestionItem(
                    title = entry.title,
                    source = if (entry.count >= 2) SuggestionSource.FREQUENT else SuggestionSource.RECENT,
                    count = entry.count,
                    lastUsedDate = entry.lastUsedDate,
                    amountPaisa = entry.amountPaisa,
                    paymentMethod = entry.paymentMethod
                )
            }

        val defaultsById = CATEGORY_DEFAULT_SUGGESTIONS[categoryId]
        val defaultsByName = if (defaultsById == null && categoryName != null) {
            val slug = categoryName.trim().lowercase().replace(Regex("\\s+"), "-")
            CATEGORY_DEFAULT_SUGGESTIONS.entries.firstOrNull { it.key.endsWith(slug) }?.value
        } else null

        val defaultList = defaultsById ?: defaultsByName ?: emptyList()
        val defaultItems = mutableListOf<CategorySuggestionItem>()
        for (label in defaultList) {
            val key = label.trim().lowercase()
            if (seen.contains(key) || ignoredSuggestions.contains(key)) continue
            seen.add(key)
            defaultItems.add(
                CategorySuggestionItem(
                    title = label,
                    source = SuggestionSource.DEFAULT,
                    count = 0
                )
            )
        }

        val combined = rankedHistory + defaultItems
        val filtered = if (normalizedQuery.isNotEmpty()) {
            combined.filter { it.title.lowercase().contains(normalizedQuery) }
        } else {
            combined
        }
        return filtered.take(limit)
    }

    fun computeSmartSuggestion(
        titleQuery: String,
        type: TransactionType,
        history: List<TransactionWithCategory>,
        categories: List<Category>
    ): SmartTransactionSuggestion? {
        val normalized = titleQuery.trim().lowercase()
        if (normalized.length < 2) return null

        val activeCategories = categories.filter { it.type == type && !it.isArchived }.associateBy { it.id }

        val matches = history.filter { tx ->
            tx.type == type &&
                activeCategories.containsKey(tx.categoryId) &&
                (tx.title.lowercase().contains(normalized) || normalized.contains(tx.title.lowercase()))
        }

        if (matches.isNotEmpty()) {
            val bestCategoryId = matches.groupingBy { it.categoryId }.eachCount().maxByOrNull { it.value }?.key
            val bestMethod = matches.groupingBy { it.paymentMethod }.eachCount().maxByOrNull { it.value }?.key
            val latestMatch = matches.firstOrNull { it.categoryId == bestCategoryId } ?: matches.first()
            val cat = activeCategories[bestCategoryId] ?: return null

            return SmartTransactionSuggestion(
                categoryId = cat.id,
                categoryName = cat.name,
                paymentMethod = bestMethod,
                suggestedAmountPaisa = latestMatch.amountPaisa,
                reason = "Based on ${matches.size} past \"${latestMatch.title}\" ${if (matches.size == 1) "entry" else "entries"}"
            )
        }

        for (rule in KEYWORD_RULES) {
            if (rule.type != type) continue
            val matchedKw = rule.keywords.firstOrNull { normalized.contains(it) } ?: continue
            val cat = activeCategories[rule.categoryId] ?: continue
            return SmartTransactionSuggestion(
                categoryId = cat.id,
                categoryName = cat.name,
                paymentMethod = rule.paymentMethod,
                reason = "Smart match for \"$matchedKw\""
            )
        }
        return null
    }

    fun getFrequentExpenseTemplates(
        history: List<TransactionWithCategory>,
        limit: Int = 5
    ): List<FrequentTemplate> {
        val buckets = linkedMapOf<String, FrequentTemplate>()
        for (tx in history) {
            if (tx.type != TransactionType.EXPENSE) continue
            val key = "${tx.title.trim().lowercase()}__${tx.categoryId}"
            val existing = buckets[key]
            if (existing != null) {
                buckets[key] = existing.copy(count = existing.count + 1)
            } else {
                buckets[key] = FrequentTemplate(
                    title = tx.title,
                    categoryId = tx.categoryId,
                    categoryName = tx.categoryName,
                    categoryIcon = tx.categoryIcon,
                    paymentMethod = tx.paymentMethod,
                    amountPaisa = tx.amountPaisa,
                    count = 1
                )
            }
        }
        return buckets.values.sortedByDescending { it.count }.take(limit)
    }

    fun getOfflineInsight(
        month: String,
        allTransactions: List<TransactionWithCategory>
    ): OfflineInsight? {
        val currentTxs = allTransactions.filter {
            it.type == TransactionType.EXPENSE && it.transactionDate.startsWith("$month-")
        }
        if (currentTxs.isEmpty()) return null

        val prevMonth = DateUtils.shiftMonth(month, -1)
        val prevTxs = allTransactions.filter {
            it.type == TransactionType.EXPENSE && it.transactionDate.startsWith("$prevMonth-")
        }

        val currentTotal = currentTxs.sumOf { it.amountPaisa }
        val prevTotal = prevTxs.sumOf { it.amountPaisa }

        if (prevTotal > 0L) {
            val diffPct = (((currentTotal - prevTotal).toDouble() / prevTotal.toDouble()) * 100.0).roundToInt()
            if (diffPct <= -5) {
                return OfflineInsight(
                    title = "Smart Pace Check",
                    message = "You've spent ${abs(diffPct)}% less than last month (${CurrencyUtils.formatBDT(prevTotal - currentTotal)} saved so far).",
                    tone = InsightTone.POSITIVE
                )
            }
            if (diffPct >= 15) {
                return OfflineInsight(
                    title = "Spending Pace Alert",
                    message = "Expenses are $diffPct% higher than last month (+${CurrencyUtils.formatBDT(currentTotal - prevTotal)}).",
                    tone = InsightTone.WARNING
                )
            }
        }

        val topCat = currentTxs.groupBy { it.categoryId }
            .mapValues { (_, list) -> list.first().categoryName to list.sumOf { it.amountPaisa } }
            .values
            .maxByOrNull { it.second }

        if (topCat != null && currentTotal > 0L) {
            val pct = ((topCat.second.toDouble() / currentTotal.toDouble()) * 100.0).roundToInt()
            return OfflineInsight(
                title = "Top Expense Driver",
                message = "${topCat.first} makes up $pct% (${CurrencyUtils.formatBDT(topCat.second)}) of your spending this month.",
                tone = InsightTone.NEUTRAL
            )
        }
        return null
    }
}
