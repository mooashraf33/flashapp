import React, { useState, useEffect, useRef } from 'react';
import {
    StyleSheet,
    Text,
    View,
    TouchableOpacity,
    Switch,
    ScrollView,
    SafeAreaView,
    StatusBar,
    Platform,
    Alert,
    Linking,
    AppState,
} from 'react-native';
import {
    testFlash,
    setSettings,
    checkPermissions,
    requestNotificationAccess,
    requestPhoneStatePermission,
    requestCameraPermission,
    requestIgnoreBatteryOptimizations,
    requestNotificationListenerAccess,
} from './modules/flash-alert';

export default function App() {
    const [settings, setSettingsState] = useState({
        enabled: true,
        callsEnabled: true,
        notifsEnabled: true,
    });
    const [permissions, setPermissions] = useState({
        camera: false,
        phoneState: false,
        notificationListener: false,
        batteryOptimization: false,
    });
    const [loading, setLoading] = useState(false);
    const appStateRef = useRef(AppState.currentState);

    useEffect(() => {
        loadPermissions();
        // Listen for app state changes to re-check permissions when app returns to foreground
        const subscription = AppState.addEventListener('change', (nextAppState) => {
            // Only re-check when app goes from background to foreground
            if (appStateRef.current.match(/inactive|background/) && nextAppState === 'active') {
                loadPermissions();
                // Check if we need to restart the flash service
                checkAndRestartFlashService();
            }
            appStateRef.current = nextAppState;
        });
        return () => subscription.remove();
    }, []);

    const loadPermissions = async () => {
        try {
            const perms = await checkPermissions();
            const hasUpdated = {
                camera: perms.camera !== permissions.camera,
                phoneState: perms.phoneState !== permissions.phoneState,
                notificationListener: perms.notificationListener !== permissions.notificationListener,
                batteryOptimization: perms.batteryOptimization !== permissions.batteryOptimization,
            };
            setPermissions({
                camera: perms.camera || false,
                phoneState: perms.phoneState || false,
                notificationListener: perms.notificationListener || false,
                batteryOptimization: perms.batteryOptimization || false,
            });
            // If critical permissions were revoked, request them (pass fresh data to avoid stale state)
            if (hasUpdated.notificationListener || hasUpdated.batteryOptimization) {
                requestMissingPermissions(perms);
            }
            // If notification listener is not enabled, show a clear message
            if (!perms.notificationListener) {
                Alert.alert(
                    'Notification Access Required',
                    'To receive message/notification flashes, you must manually enable "Lightning Flash Alert" in:\n\nSettings → Notifications → Notification access'
                );
            }
        } catch (e) {
            console.error('Failed to load permissions', e);
        }
    };

    const requestMissingPermissions = async (perms) => {
        // Request notification listener access if not granted
        if (!perms.notificationListener) {
            await requestNotificationListenerAccess();
        }

        // Request battery optimization exemption if not exempted
        if (!perms.batteryOptimization) {
            await requestIgnoreBatteryOptimizations();
        }
    };

    const checkAndRestartFlashService = async () => {
        // Check if the flash service needs to be restarted
        const perms = await checkPermissions();
        const serviceEnabled = perms.service_enabled ?? true;
        const callsEnabled = perms.calls_enabled ?? true;

        // If service was disabled or permissions changed, re-enable
        if (!serviceEnabled || !callsEnabled) {
            setSettings({
                enabled: true,
                callsEnabled: true,
                notifsEnabled: true,
            });
            setSettingsState({
                enabled: true,
                callsEnabled: true,
                notifsEnabled: true,
            });
        }
    };

    const handleToggle = (key, value) => {
        setSettingsState((prev) => ({ ...prev, [key]: value }));
        setSettings(
            settings.enabled,
            settings.callsEnabled,
            settings.notifsEnabled
        );
    };

    const handleMasterToggle = (value) => {
        setSettingsState((prev) => ({ ...prev, enabled: value }));
        setSettings(value, settings.callsEnabled, settings.notifsEnabled);
    };

    const handleTestFlash = async () => {
        setLoading(true);
        try {
            await testFlash();
        } catch (e) {
            Alert.alert('Flash Error', 'Unable to trigger flashlight. Make sure camera permission is granted.');
        } finally {
            setLoading(false);
        }
    };

    const openSettings = () => {
        Linking.openSettings();
    };

    return (
        <SafeAreaView style={styles.container}>
            <StatusBar barStyle="light-content" backgroundColor="#121212" />
            <ScrollView contentContainerStyle={styles.scrollContent}>
                <View style={styles.header}>
                    <Text style={styles.title}>⚡ Lightning Flash</Text>
                    <Text style={styles.subtitle}>Flash Alert for Calls & Notifications</Text>
                </View>

                <View style={styles.card}>
                    <Text style={styles.sectionTitle}>Master Switch</Text>
                    <View style={styles.toggleRow}>
                        <Text style={styles.toggleLabel}>Enable Flash Alert Service</Text>
                        <Switch
                            value={settings.enabled}
                            onValueChange={handleMasterToggle}
                            trackColor={{ false: '#757575', true: '#00ff88' }}
                            thumbColor={settings.enabled ? '#00ff88' : '#ffffff'}
                        />
                    </View>
                </View>

                <View style={styles.card}>
                    <Text style={styles.sectionTitle}>Triggers</Text>
                    <View style={styles.toggleRow}>
                        <Text style={styles.toggleLabel}>Incoming Calls</Text>
                        <Switch
                            value={settings.callsEnabled}
                            onValueChange={(v) => handleToggle('callsEnabled', v)}
                            disabled={!settings.enabled}
                            trackColor={{ false: '#757575', true: '#00ff88' }}
                            thumbColor={settings.enabled ? '#00ff88' : '#ffffff'}
                        />
                    </View>
                    <View style={styles.toggleRow}>
                        <Text style={styles.toggleLabel}>Messages / Notifications</Text>
                        <Switch
                            value={settings.notifsEnabled}
                            onValueChange={(v) => handleToggle('notifsEnabled', v)}
                            disabled={!settings.enabled}
                            trackColor={{ false: '#757575', true: '#00ff88' }}
                            thumbColor={settings.enabled ? '#00ff88' : '#ffffff'}
                        />
                    </View>
                </View>

                <View style={styles.card}>
                    <Text style={styles.sectionTitle}>Test</Text>
                    <TouchableOpacity
                        style={[
                            styles.testButton,
                            loading && styles.testButtonLoading,
                        ]}
                        onPress={handleTestFlash}
                        disabled={loading}
                    >
                        <Text style={styles.testButtonText}>
                            {loading ? 'Testing...' : 'Test Lightning Flash ⚡'}
                        </Text>
                    </TouchableOpacity>
                </View>

                <View style={styles.card}>
                    <Text style={styles.sectionTitle}>Permissions</Text>
                    {permissions.camera ? (
                        <View style={styles.permissionRow}>
                            <Text style={styles.permissionLabel}>Camera / Flashlight</Text>
                            <Text style={styles.permissionStatusGranted}>✓ Granted</Text>
                        </View>
                    ) : (
                        <TouchableOpacity
                            style={styles.permissionRow}
                            onPress={requestCameraPermission}
                        >
                            <Text style={styles.permissionLabel}>Camera / Flashlight</Text>
                            <Text style={styles.permissionStatusDenied}>✗ Not Granted</Text>
                        </TouchableOpacity>
                    )}
                    {permissions.phoneState ? (
                        <View style={styles.permissionRow}>
                            <Text style={styles.permissionLabel}>Phone State (Calls)</Text>
                            <Text style={styles.permissionStatusGranted}>✓ Granted</Text>
                        </View>
                    ) : (
                        <TouchableOpacity
                            style={styles.permissionRow}
                            onPress={requestPhoneStatePermission}
                        >
                            <Text style={styles.permissionLabel}>Phone State (Calls)</Text>
                            <Text style={styles.permissionStatusDenied}>✗ Not Granted</Text>
                        </TouchableOpacity>
                    )}
                    {permissions.notificationListener ? (
                        <View style={styles.permissionRow}>
                            <Text style={styles.permissionLabel}>Notification Listener</Text>
                            <Text style={styles.permissionStatusGranted}>✓ Granted</Text>
                        </View>
                    ) : (
                        <TouchableOpacity
                            style={styles.permissionRow}
                            onPress={requestNotificationAccess}
                        >
                            <Text style={styles.permissionLabel}>Notification Listener</Text>
                            <Text style={styles.permissionStatusDenied}>✗ Not Granted</Text>
                        </TouchableOpacity>
                    )}
                    {permissions.batteryOptimization ? (
                        <View style={styles.permissionRow}>
                            <Text style={styles.permissionLabel}>Battery Optimization</Text>
                            <Text style={styles.permissionStatusGranted}>✓ Exempted</Text>
                        </View>
                    ) : (
                        <TouchableOpacity
                            style={styles.permissionRow}
                            onPress={requestIgnoreBatteryOptimizations}
                        >
                            <Text style={styles.permissionLabel}>Battery Optimization</Text>
                            <Text style={styles.permissionStatusDenied}>✗ Not Exempted</Text>
                        </TouchableOpacity>
                    )}
                </View>

                <View style={styles.card}>
                    <Text style={styles.sectionTitle}>Sound Mode</Text>
                    <View style={styles.infoRow}>
                        <Text style={styles.infoLabel}>Flash only in Normal Sound Mode</Text>
                        <Text style={styles.infoValue}>Silent / Vibrate / DND = No Flash</Text>
                    </View>
                </View>

                <View style={styles.footer}>
                    <Text style={styles.footerText}>
                        Grant all permissions above for reliable background operation.
                    </Text>
                    <TouchableOpacity style={styles.openSettingsBtn} onPress={openSettings}>
                        <Text style={styles.openSettingsText}>Open System Settings</Text>
                    </TouchableOpacity>
                </View>
            </ScrollView>
        </SafeAreaView>
    );
}

const styles = StyleSheet.create({
    container: {
        flex: 1,
        backgroundColor: '#121212',
    },
    scrollContent: {
        padding: 20,
        paddingBottom: 40,
    },
    header: {
        alignItems: 'center',
        marginBottom: 30,
    },
    title: {
        fontSize: 32,
        fontWeight: 'bold',
        color: '#00ff88',
        marginBottom: 8,
    },
    subtitle: {
        fontSize: 16,
        color: '#888888',
    },
    card: {
        backgroundColor: '#1e1e1e',
        borderRadius: 16,
        padding: 20,
        marginBottom: 20,
        borderWidth: 1,
        borderColor: '#333333',
    },
    sectionTitle: {
        fontSize: 18,
        fontWeight: '600',
        color: '#ffffff',
        marginBottom: 16,
    },
    toggleRow: {
        flexDirection: 'row',
        justifyContent: 'space-between',
        alignItems: 'center',
        paddingVertical: 10,
        borderBottomWidth: 1,
        borderBottomColor: '#333333',
    },
    toggleLabel: {
        fontSize: 16,
        color: '#ffffff',
        flex: 1,
    },
    testButton: {
        backgroundColor: '#00ff88',
        borderRadius: 12,
        paddingVertical: 16,
        alignItems: 'center',
        marginTop: 10,
    },
    testButtonLoading: {
        backgroundColor: '#666666',
    },
    testButtonText: {
        fontSize: 16,
        fontWeight: 'bold',
        color: '#121212',
    },
    permissionRow: {
        flexDirection: 'row',
        justifyContent: 'space-between',
        alignItems: 'center',
        paddingVertical: 12,
        borderBottomWidth: 1,
        borderBottomColor: '#333333',
    },
    permissionLabel: {
        fontSize: 15,
        color: '#ffffff',
        flex: 1,
    },
    permissionStatusGranted: {
        fontSize: 14,
        color: '#00ff88',
        fontWeight: '600',
    },
    permissionStatusDenied: {
        fontSize: 14,
        color: '#ff4444',
        fontWeight: '600',
    },
    infoRow: {
        flexDirection: 'row',
        alignItems: 'center',
        gap: 8,
    },
    infoLabel: {
        fontSize: 14,
        color: '#cccccc',
    },
    infoValue: {
        fontSize: 14,
        color: '#ff4444',
        fontWeight: '600',
    },
    footer: {
        alignItems: 'center',
        marginTop: 20,
    },
    footerText: {
        fontSize: 13,
        color: '#666666',
        textAlign: 'center',
        marginBottom: 12,
    },
    openSettingsBtn: {
        backgroundColor: '#333333',
        borderRadius: 8,
        paddingVertical: 10,
        paddingHorizontal: 20,
    },
    openSettingsText: {
        fontSize: 14,
        color: '#00ff88',
    },
});
