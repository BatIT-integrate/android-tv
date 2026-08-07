package app.universalmedia.androidtv.data

import android.content.Context
import app.universalmedia.androidtv.model.ManifestContentItem

class EntitlementStore(context: Context) {
    private val prefs = context.getSharedPreferences("entitlements", Context.MODE_PRIVATE)

    fun isSignedIn(): Boolean = prefs.getBoolean(KEY_SIGNED_IN, false)

    fun setSignedIn(value: Boolean) {
        prefs.edit().putBoolean(KEY_SIGNED_IN, value).apply()
    }

    fun unlockProduct(productId: String) {
        prefs.edit().putBoolean(productKey(productId), true).apply()
    }

    fun hasProduct(productId: String): Boolean =
        prefs.getBoolean(productKey(productId), false)

    fun canAccess(content: ManifestContentItem): Boolean {
        val entitlement = content.entitlement ?: return true
        if (!entitlement.required) return true
        if (entitlement.authRequired && !isSignedIn()) return false
        val productId = entitlement.productId
        return productId == null || hasProduct(productId)
    }

    fun denialReason(content: ManifestContentItem): String {
        val entitlement = content.entitlement
        return when {
            entitlement == null || !entitlement.required -> ""
            entitlement.authRequired && !isSignedIn() -> "Потрібен вхід, щоб відкрити це медіа."
            entitlement.productId != null && !hasProduct(entitlement.productId) ->
                entitlement.reason ?: "Потрібен доступ до пакета ${entitlement.productId}."
            else -> entitlement.reason ?: "Потрібен доступ."
        }
    }

    companion object {
        private const val KEY_SIGNED_IN = "signed_in"

        private fun productKey(productId: String): String = "product:$productId"
    }
}
