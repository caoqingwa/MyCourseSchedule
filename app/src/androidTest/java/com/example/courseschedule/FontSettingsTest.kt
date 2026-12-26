package com.example.courseschedule

import android.content.Context
import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.example.courseschedule.util.SettingsPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FontSettingsTest {
    @Test
    fun migratesCustomSizeAndRemembersSystemChoiceIndependently() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = object : ContextWrapper(instrumentation.context) {
            override fun getSharedPreferences(name: String, mode: Int) =
                baseContext.getSharedPreferences("font-test", Context.MODE_PRIVATE)
        }
        val prefs = context.getSharedPreferences("font-test", Context.MODE_PRIVATE)
        try {
            prefs.edit().clear().apply()
            SettingsPrefs.init(context)
            assertTrue(SettingsPrefs.followSystemFont.value)
            prefs.edit().putFloat("font_scale", 1.2f).apply()
            SettingsPrefs.init(context)
            assertFalse(SettingsPrefs.followSystemFont.value)
            SettingsPrefs.setFollowSystemFont(true)
            SettingsPrefs.init(context)
            assertTrue(SettingsPrefs.followSystemFont.value)
            assertEquals(1.2f, SettingsPrefs.fontScale.value, 0f)
            SettingsPrefs.setFollowSystemFont(false)
            SettingsPrefs.setFontScale(1f)
            SettingsPrefs.init(context)
            assertFalse(SettingsPrefs.followSystemFont.value)
        } finally {
            SettingsPrefs.init(instrumentation.targetContext)
            prefs.edit().clear().apply()
        }
    }
}
