package com.yanbo.androidagent.ui.permission

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun ScreenCapturePermissionDialog(
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    var showDialog by remember { mutableStateOf(true) }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
                onDismiss()
            },
            title = { Text("需要屏幕截图权限") },
            text = { Text("为了识别页面内容，需要您授权屏幕截图权限。请在系统对话框中允许。") },
            confirmButton = {
                Button(onClick = {
                    showDialog = false
                    onRequestPermission()
                }) {
                    Text("授权")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDialog = false
                    onDismiss()
                }) {
                    Text("取消")
                }
            }
        )
    }
}
