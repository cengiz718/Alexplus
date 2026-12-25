package com.example.navigation

object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val SKIN_ANALYSIS = "skin_analysis"
    const val HAIR_ANALYSIS = "hair_analysis"
    const val BODY_RECOGNITION = "body_recognition"
    const val CAMERA_CENTER = "camera_center"
    const val CUSTOMERS = "customers"
    const val CUSTOMER_FORM = "customer_form?customerId={customerId}"
    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"
    const val SESSIONS = "sessions?customerId={customerId}"
    const val NEW_SESSION = "new_session?customerId={customerId}"
    const val COMPARISON = "comparison"
    const val REPORTS = "reports"
    const val ASSISTANT = "assistant"
    const val STATISTICS = "statistics"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val CAMERA_SETTINGS = "camera_settings"
    const val DATA_SECURITY = "data_security"
    const val SYSTEM_INFO = "system_info"

    fun customerForm(customerId: Long = -1L): String = "customer_form?customerId=$customerId"
    fun customerDetail(customerId: Long): String = "customer_detail/$customerId"
    fun sessions(customerId: Long = -1L): String = "sessions?customerId=$customerId"
    fun newSession(customerId: Long = -1L): String = "new_session?customerId=$customerId"
}
