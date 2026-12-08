package com.thodu.familyassist

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.thodu.familyassist.ui.AppRoot
import com.thodu.familyassist.ui.ThoduTheme
import com.thodu.familyassist.util.LocaleHelper

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ThoduTheme {
                AppRoot(vm)
            }
        }
    }
}
