package com.jeiel85.wildhavenidle.renew

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.jeiel85.wildhavenidle.core.time.SystemTimeProvider
import com.jeiel85.wildhavenidle.data.local.GameStateDataStore
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.renew.ui.theme.HavenTheme
import com.jeiel85.wildhavenidle.shop.AdExtras
import com.jeiel85.wildhavenidle.shop.DailyCount
import com.jeiel85.wildhavenidle.shop.LocalStore
import com.jeiel85.wildhavenidle.shop.PlayShop
import com.jeiel85.wildhavenidle.shop.Store
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var audio: HavenAudio
    private lateinit var shop: PlayShop
    private lateinit var extras: AdExtras

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 풍경 위쪽이 밝은 하늘이라 시스템 다크 모드에서도 시스템 바 아이콘을 어둡게 둔다.
        val bars = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)

        audio = HavenAudio(this)
        val kept = AdExtras.kept(this)
        shop = PlayShop(this, kept)
        extras = AdExtras(this, shop, DailyCount(kept))
        val store = Store(shop, extras)
        val clock = SystemTimeProvider
        val repository = GameRepository(GameStateDataStore(this, clock::nowMillis), clock)
        val viewModel = ViewModelProvider(this, HavenViewModel.factory(repository, clock))[HavenViewModel::class.java]

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.runWhileVisible() }
        }
        setContent {
            HavenTheme {
                CompositionLocalProvider(LocalAudio provides audio, LocalStore provides store) { HavenApp(viewModel) }
            }
        }
    }

    override fun onStart() { super.onStart(); audio.setForeground(true); extras.resume() }
    override fun onStop() { audio.setForeground(false); super.onStop() }
    override fun onDestroy() { audio.release(); extras.close(); shop.close(); super.onDestroy() }
}
