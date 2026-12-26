package com.leyutek.nibpmonitor.resource;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PermissionPolicyTest {
    @Test
    public void bluetoothUsesLegacyLocationPermissionsForTargetSdk28() {
        assertArrayEquals(new String[]{
                PermissionPolicy.FINE_LOCATION, PermissionPolicy.COARSE_LOCATION
        }, PermissionPolicy.requiredPermissions(PermissionKind.BLUETOOTH, 28));
        assertArrayEquals(PermissionPolicy.requiredPermissions(PermissionKind.BLUETOOTH, 28),
                PermissionPolicy.requiredPermissions(PermissionKind.BLUETOOTH, 37));
    }

    @Test
    public void notificationIsOnlyRuntimeRequiredOnApi33AndAbove() {
        assertArrayEquals(new String[0], PermissionPolicy.requiredPermissions(PermissionKind.NOTIFICATION, 32));
        assertArrayEquals(new String[]{PermissionPolicy.POST_NOTIFICATIONS},
                PermissionPolicy.requiredPermissions(PermissionKind.NOTIFICATION, 33));
        assertArrayEquals(new String[]{PermissionPolicy.POST_NOTIFICATIONS},
                PermissionPolicy.requiredPermissions(PermissionKind.NOTIFICATION, 37));
    }

    @Test
    public void legacyStorageOnlyBelowApi29() {
        assertArrayEquals(new String[]{PermissionPolicy.WRITE_EXTERNAL_STORAGE},
                PermissionPolicy.requiredPermissions(PermissionKind.STORAGE, 28));
        assertArrayEquals(new String[0], PermissionPolicy.requiredPermissions(PermissionKind.STORAGE, 29));
    }

    @Test
    public void allGrantedRequiresEveryResultAndRejectsEmptyArray() {
        assertTrue(PermissionPolicy.allGranted(new int[]{0, 0}));
        assertFalse(PermissionPolicy.allGranted(new int[]{0, -1}));
        assertFalse(PermissionPolicy.allGranted(new int[0]));
        assertFalse(PermissionPolicy.allGranted(null));
    }
}
