import { requireNativeModule } from 'expo-modules-core';

const FlashAlertModule = requireNativeModule('FlashAlert');

export function testFlash() {
  return FlashAlertModule.testFlash();
}

export function setSettings(enabled: boolean, callsEnabled: boolean, notifsEnabled: boolean) {
  return FlashAlertModule.setSettings(enabled, callsEnabled, notifsEnabled);
}

export function checkPermissions() {
  return FlashAlertModule.checkPermissions();
}

export function requestNotificationAccess() {
  return FlashAlertModule.requestNotificationAccess();
}

export function requestNotificationListenerAccess() {
  return FlashAlertModule.requestNotificationListenerAccess();
}

export function requestPhoneStatePermission() {
  return FlashAlertModule.requestPhoneStatePermission();
}

export function requestCameraPermission() {
  return FlashAlertModule.requestCameraPermission();
}

export function requestIgnoreBatteryOptimizations() {
  return FlashAlertModule.requestIgnoreBatteryOptimizations();
}
