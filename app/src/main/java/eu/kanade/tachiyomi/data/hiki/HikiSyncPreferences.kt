package eu.kanade.tachiyomi.data.hiki

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore

@Inject
@SingleIn(AppScope::class)
class HikiSyncPreferences(
    preferenceStore: PreferenceStore,
) {

    val supabaseUrl: Preference<String> = preferenceStore.getString("hiki_sync_url", "")

    // Private keys are left out of backups.
    val supabaseKey: Preference<String> = preferenceStore.getString(Preference.privateKey("hiki_sync_key"), "")

    val email: Preference<String> = preferenceStore.getString(Preference.privateKey("hiki_sync_email"), "")

    val password: Preference<String> = preferenceStore.getString(Preference.privateKey("hiki_sync_password"), "")

    /** Hours between automatic syncs, 0 means off. */
    val intervalHours: Preference<Int> = preferenceStore.getInt("hiki_sync_interval", 0)

    val lastSync: Preference<String> = preferenceStore.getString(Preference.appStateKey("hiki_sync_last"), "")
}
