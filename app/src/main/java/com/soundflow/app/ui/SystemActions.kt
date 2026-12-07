package com.soundflow.app.ui

/** Things the UI can ask the system to open. Built once in the root composable. */
class SystemActions(
    val openDndAccess: () -> Unit,
    val openExactAlarmSettings: () -> Unit,
    val fixNotifications: () -> Unit,
    val openAppSettings: () -> Unit,
)
