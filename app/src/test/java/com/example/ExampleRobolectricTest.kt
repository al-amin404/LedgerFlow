package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.cloud.AppSignatureInspector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("HisabBee", appName)
    assertEquals("Unlock HisabBee", context.getString(R.string.biometric_lock_title))
  }

  @Test
  fun `build config and signature inspector reflect HisabBee app identity`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("com.aistudio.ledgerflow.kpxmrv", BuildConfig.APPLICATION_ID)
    assertEquals(3, BuildConfig.VERSION_CODE)
    assertEquals("1.1.0", BuildConfig.VERSION_NAME)

    val info = AppSignatureInspector.inspect(context)
    assertEquals(context.packageName, info.packageName)
    assertTrue(info.versionName.isNotBlank())
    assertTrue(info.sha1.isNotBlank())
    assertTrue(info.sha256.isNotBlank())
  }
}
