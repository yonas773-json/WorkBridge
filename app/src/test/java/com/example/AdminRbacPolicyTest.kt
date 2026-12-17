package com.example

import com.example.data.model.AdminAssignment
import com.example.data.model.PlatformConfig
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WorkBridgeCatalog
import com.example.ui.screens.maskSensitiveEmail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminRbacPolicyTest {

    @Test
    fun selfSelectableRoles_excludesAllPrivilegedRoles() {
        val allowed = UserRole.selfSelectableRoles
        assertEquals(listOf(UserRole.JOB_SEEKER, UserRole.EMPLOYER, UserRole.FREELANCER), allowed)
        assertFalse(allowed.contains(UserRole.SUPER_ADMIN))
        assertFalse(allowed.contains(UserRole.ADMIN))
        assertFalse(allowed.contains(UserRole.MODERATOR))
    }

    @Test
    fun assignableStaffRoles_excludesSuperAdmin() {
        val assignable = UserRole.assignableStaffRoles
        assertEquals(listOf(UserRole.ADMIN, UserRole.MODERATOR), assignable)
        assertFalse(assignable.contains(UserRole.SUPER_ADMIN))
    }

    @Test
    fun superAdminHasFullAuthority() {
        val role = UserRole.SUPER_ADMIN
        assertTrue(role.isStaffRole())
        assertTrue(role.isSuperAdmin())
        assertTrue(role.canManageCompanies())
        assertTrue(role.canManageUsers())
        assertTrue(role.canManageJobs())
        assertTrue(role.canDeleteJobs())
        assertTrue(role.canModerateContent())
        assertTrue(role.canManageAdmins())
        assertTrue(role.canManageSystemConfig())
        assertTrue(role.canViewAuditLogs())
    }

    @Test
    fun adminHasScopedAuthorityWithoutGovernanceRights() {
        val role = UserRole.ADMIN
        assertTrue(role.isStaffRole())
        assertFalse(role.isSuperAdmin())
        assertTrue(role.canManageCompanies())
        assertTrue(role.canManageUsers())
        assertTrue(role.canManageJobs())
        assertTrue(role.canDeleteJobs())
        assertTrue(role.canModerateContent())
        assertFalse(role.canManageAdmins())
        assertFalse(role.canManageSystemConfig())
        assertFalse(role.canViewAuditLogs())
    }

    @Test
    fun moderatorCanOnlyModerateContent() {
        val role = UserRole.MODERATOR
        assertTrue(role.isStaffRole())
        assertFalse(role.isSuperAdmin())
        assertTrue(role.canModerateContent())
        assertFalse(role.canManageCompanies())
        assertFalse(role.canManageUsers())
        assertFalse(role.canManageJobs())
        assertFalse(role.canDeleteJobs())
        assertFalse(role.canManageAdmins())
        assertFalse(role.canManageSystemConfig())
        assertFalse(role.canViewAuditLogs())
    }

    @Test
    fun ordinaryMarketplaceRolesHaveZeroAdminCapabilities() {
        listOf(UserRole.JOB_SEEKER, UserRole.EMPLOYER, UserRole.FREELANCER, UserRole.RECRUITER).forEach { role ->
            assertFalse(role.isStaffRole())
            assertFalse(role.canModerateContent())
            assertFalse(role.canManageUsers())
            assertFalse(role.canManageJobs())
            assertFalse(role.canManageCompanies())
            assertFalse(role.canManageAdmins())
            assertFalse(role.canManageSystemConfig())
            assertFalse(role.canViewAuditLogs())
        }
    }

    @Test
    fun adminAssignmentIsActiveStaffRequiresActiveStatusAndStaffRole() {
        assertTrue(AdminAssignment(userId = "u1", role = "SUPER_ADMIN", status = "ACTIVE").isActiveStaff())
        assertTrue(AdminAssignment(userId = "u2", role = "ADMIN", status = "ACTIVE").isActiveStaff())
        assertTrue(AdminAssignment(userId = "u3", role = "MODERATOR", status = "ACTIVE").isActiveStaff())
        assertFalse(AdminAssignment(userId = "u4", role = "SUPER_ADMIN", status = "SUSPENDED").isActiveStaff())
        assertFalse(AdminAssignment(userId = "u5", role = "JOB_SEEKER", status = "ACTIVE").isActiveStaff())
    }

    @Test
    fun userProfileSuspensionAndEmailMasking() {
        assertFalse(UserProfile(accountStatus = "ACTIVE").isSuspended())
        assertTrue(UserProfile(accountStatus = "SUSPENDED").isSuspended())
        assertEquals("y***@gmail.com", maskSensitiveEmail("yonas@gmail.com", revealed = false))
        assertEquals("yonas@gmail.com", maskSensitiveEmail("yonas@gmail.com", revealed = true))
    }

    @Test
    fun effectiveJobCategoriesFallsBackToDefaultsWhenEmpty() {
        assertEquals(WorkBridgeCatalog.jobCategories, WorkBridgeCatalog.effectiveJobCategories(null))
        assertEquals(
            WorkBridgeCatalog.jobCategories,
            WorkBridgeCatalog.effectiveJobCategories(PlatformConfig(categories = emptyList()))
        )
        assertEquals(
            listOf("AI Engineering", "FinTech"),
            WorkBridgeCatalog.effectiveJobCategories(PlatformConfig(categories = listOf("AI Engineering", "", "FinTech")))
        )
    }
}
