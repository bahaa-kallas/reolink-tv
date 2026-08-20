package com.reolinktv.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.reolinktv.app.ui.ReolinkTvApp
import com.reolinktv.app.ui.theme.ReolinkTvTheme

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as ReolinkTvApplication).container
        setContent {
            ReolinkTvTheme {
                ReolinkTvApp(container)
            }
        }
    }
}
