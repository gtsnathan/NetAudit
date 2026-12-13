package com.netaudit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.netaudit.app.ui.NetAuditApp
import com.netaudit.app.ui.theme.NetAuditTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NetAuditTheme {
                NetAuditApp()
            }
        }
    }
}
