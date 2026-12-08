package com.example.pawlyapp.ui.auth.network

import android.Manifest
import android.content.pm.PackageManager
import android.security.NetworkSecurityPolicy
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PawlyLocalNetworkTest {
    @Test
    fun debugPermitsHttpOnlyForLocalBackendHosts() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(PackageManager.PERMISSION_GRANTED, context.checkSelfPermission(Manifest.permission.INTERNET))

        val policy = NetworkSecurityPolicy.getInstance()
        assertTrue(policy.isCleartextTrafficPermitted("10.0.2.2"))
        assertTrue(policy.isCleartextTrafficPermitted("127.0.0.1"))
        assertFalse(policy.isCleartextTrafficPermitted("example.org"))
    }

    @Test
    fun defaultEndpointMatchesDevice() {
        val host = InstrumentationRegistry.getArguments().getString("pawlyExpectedLocalHost")
        assumeNotNull(host)
        assertEquals("http://$host:4000/p/qa", PawlyGraphQl.localPublicPreview("qa"))
    }

    @Test
    fun localBackendAnswersGraphQl() = runBlocking {
        assumeNotNull(InstrumentationRegistry.getArguments().getString("pawlyExpectedLocalHost"))
        val result = PawlyGraphQl.request("{ __typename }", "__typename", String::class.java)
        assertEquals("Query", result)
    }
}
