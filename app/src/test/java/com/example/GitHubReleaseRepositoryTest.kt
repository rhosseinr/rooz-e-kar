package com.example

import com.example.data.GitHubReleaseRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubReleaseRepositoryTest {

    @Test
    fun normalizeRepoSlug_acceptsValidFormats() {
        assertEquals("owner/roozkar", GitHubReleaseRepository.normalizeRepoSlug("owner/roozkar"))
        assertEquals("owner/roozkar", GitHubReleaseRepository.normalizeRepoSlug("  https://github.com/owner/roozkar  "))
        assertEquals("owner/roozkar", GitHubReleaseRepository.normalizeRepoSlug("https://github.com/owner/roozkar.git"))
        assertEquals("owner/roozkar", GitHubReleaseRepository.normalizeRepoSlug("https://github.com/owner/roozkar/releases/latest"))
        assertEquals("my-org/my_app.android", GitHubReleaseRepository.normalizeRepoSlug("github.com/my-org/my_app.android/"))
        assertEquals(
            GitHubReleaseRepository.DEFAULT_REPO_SLUG,
            GitHubReleaseRepository.normalizeRepoSlug("https://github.com/rhosseinr/rooz-e-kar"),
        )
    }

    @Test
    fun normalizeRepoSlug_rejectsInvalidFormats() {
        assertNull(GitHubReleaseRepository.normalizeRepoSlug(""))
        assertNull(GitHubReleaseRepository.normalizeRepoSlug("just-one-segment"))
        assertNull(GitHubReleaseRepository.normalizeRepoSlug("../evil"))
        assertNull(GitHubReleaseRepository.normalizeRepoSlug("owner/.."))
        assertNull(GitHubReleaseRepository.normalizeRepoSlug("owner/bad repo"))
    }

    @Test
    fun isSafeGitHubUrl_allowsOnlyHttpsGitHubHosts() {
        assertTrue(GitHubReleaseRepository.isSafeGitHubUrl("https://github.com/owner/roozkar/releases/tag/v1.0.0"))
        assertTrue(GitHubReleaseRepository.isSafeGitHubUrl("https://objects.githubusercontent.com/some/file.apk"))
        assertFalse(GitHubReleaseRepository.isSafeGitHubUrl("http://github.com/owner/roozkar"))
        assertFalse(GitHubReleaseRepository.isSafeGitHubUrl("https://evil.example.com/file.apk"))
        assertFalse(GitHubReleaseRepository.isSafeGitHubUrl("javascript:alert(1)"))
    }

    @Test
    fun isNewerVersion_comparesSemanticVersions() {
        assertTrue(GitHubReleaseRepository.isNewerVersion("v1.0.1", "1.0"))
        assertTrue(GitHubReleaseRepository.isNewerVersion("v1.10.0", "1.2.0"))
        assertTrue(GitHubReleaseRepository.isNewerVersion("2.0", "1.9.9"))
        assertTrue(GitHubReleaseRepository.isNewerVersion("v1.2.0", "1.2.0-beta.1"))
        assertFalse(GitHubReleaseRepository.isNewerVersion("v1.0.0", "1.0"))
        assertFalse(GitHubReleaseRepository.isNewerVersion("v0.9.9", "1.0"))
        assertFalse(GitHubReleaseRepository.isNewerVersion("v1.0.0-alpha.1", "1.0.0"))
        assertFalse(GitHubReleaseRepository.isNewerVersion("not-a-version", "1.0"))
    }

    @Test
    fun formatHelpers_formatDateAndBytesInPersian() {
        assertEquals("۲۰۲۶/۱۲/۲۶", GitHubReleaseRepository.formatIsoDateFa("2026-12-26T04:30:00Z"))
        assertEquals("", GitHubReleaseRepository.formatIsoDateFa("invalid"))
        assertEquals("۲٫۰ مگابایت", GitHubReleaseRepository.formatBytesFa(2L * 1024L * 1024L))
        assertEquals("۵۱۲ کیلوبایت", GitHubReleaseRepository.formatBytesFa(512L * 1024L))
        assertEquals("", GitHubReleaseRepository.formatBytesFa(0L))
    }
}
