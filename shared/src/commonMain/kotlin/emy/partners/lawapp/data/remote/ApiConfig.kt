package emy.partners.lawapp.data.remote

object ApiConfig {
    const val BASE_URL = "https://backend.lawapp50.com"
    const val GOOGLE_AUTH_URL = "$BASE_URL/api/auth/google/mobile"
    const val SELECTABLE_ACCOUNTS_PATH = "/api/v1/public/accounts/selectable"
    const val SELECT_ACCOUNT_PATH = "/api/v1/protected/accounts"
}
