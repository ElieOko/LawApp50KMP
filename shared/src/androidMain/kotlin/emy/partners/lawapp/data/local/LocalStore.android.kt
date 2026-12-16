package emy.partners.lawapp.data.local

import android.content.Context

actual fun createLocalStore(): LocalStore {
    val context = AndroidAppContext.getOrNull()
    return if (context != null) {
        AndroidLocalStore(context)
    } else {
        InMemoryLocalStore()
    }
}

private class AndroidLocalStore(
    context: Context,
) : LocalStore {
    private val prefs = context.getSharedPreferences("lawapp_auth_prefs", Context.MODE_PRIVATE)
    private val lock = Any()

    override fun getString(key: String): String? = synchronized(lock) {
        prefs.getString(key, null)
    }

    override fun putString(key: String, value: String) {
        synchronized(lock) {
            prefs.edit().putString(key, value).commit()
        }
    }

    override fun remove(key: String) {
        synchronized(lock) {
            prefs.edit().remove(key).commit()
        }
    }

    override fun clear() {
        synchronized(lock) {
            prefs.edit().clear().commit()
        }
    }
}

private class InMemoryLocalStore : LocalStore {
    private val values = mutableMapOf<String, String>()

    override fun getString(key: String): String? = values[key]

    override fun putString(key: String, value: String) {
        values[key] = value
    }

    override fun remove(key: String) {
        values.remove(key)
    }

    override fun clear() {
        values.clear()
    }
}
