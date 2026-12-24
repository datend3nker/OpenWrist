package io.github.datend3nker.openwrist.repo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalRepositoryTest {
    @Test
    fun `recognizes private addresses and local names in repository links`() {
        listOf(
            " http://192.168.1.5:8782/fdroid/repo?fingerprint=1234 ",
            "https://10.1.2.3/repo",
            "172.16.0.1:8080/repo",
            "fdroidrepo://172.31.255.255",
            "fdroidrepos://NAS.LOCAL./repo",
            "https://fdroid.link/#http://169.254.1.2/repo",
            "http://[fe80::2]/repo",
            "https://[fd00:1::1]/repo",
        ).forEach { assertTrue(it, isLocalRepository(it)) }
    }

    @Test
    fun `public addresses and invalid input do not prompt for local access`() {
        listOf(
            "https://f-droid.org/repo",
            "https://fdroid.link/#https://example.org/repo",
            "https://nas.local.example.org/192.168.1.5",
            "https://192.168.1.5@example.org",
            "http://172.15.255.255",
            "https://172.32.0.1",
            "https://[2001:db8::1]/repo",
            "https://192.168.999.999",
            "file://nas.local/repo",
            "not a url",
            "",
        ).forEach { assertFalse(it, isLocalRepository(it)) }
    }
}
