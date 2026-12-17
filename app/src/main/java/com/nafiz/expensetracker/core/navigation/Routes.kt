package com.nafiz.expensetracker.core.navigation

object Routes {
    const val DASHBOARD = "dashboard"
    const val TRANSACTIONS = "transactions"
    const val BUDGETS = "budgets"
    const val ANALYTICS = "analytics"
    const val MY_CARDS = "my_cards"
    const val NOTIFICATIONS = "notifications"
    const val QUICK_ADD = "quick_add"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"

    const val ADD_TRANSACTION = "add_transaction?type={type}"
    const val EDIT_TRANSACTION = "edit_transaction/{transactionId}"
    const val TRANSACTION_DETAIL = "transaction_detail/{transactionId}"
    const val CATEGORIES = "categories"

    fun addTransaction(type: String? = null) =
        if (type != null) "add_transaction?type=$type" else "add_transaction"
    fun editTransaction(id: String) = "edit_transaction/$id"
    fun transactionDetail(id: String) = "transaction_detail/$id"
}
