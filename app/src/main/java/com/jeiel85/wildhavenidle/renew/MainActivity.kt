package com.jeiel85.wildhavenidle.renew

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.jeiel85.wildhavenidle.core.time.SystemTimeProvider
import com.jeiel85.wildhavenidle.data.local.GameStateDataStore
import com.jeiel85.wildhavenidle.data.repository.GameRepository
import com.jeiel85.wildhavenidle.shop.AdExtras
import com.jeiel85.wildhavenidle.shop.DailyCount
import com.jeiel85.wildhavenidle.shop.LocalStore
import com.jeiel85.wildhavenidle.shop.PlayShop
import com.jeiel85.wildhavenidle.shop.Store
import com.jeiel85.wildhavenidle.view.LiveWorld
import com.jeiel85.wildhavenidle.view.StillWorld
import com.jeiel85.wildhavenidle.view.World
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var audio: HavenAudio
    private lateinit var shop: PlayShop
    private lateinit var extras: AdExtras
    private var world by mutableStateOf<World>(StillWorld())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 위아래 모두 어두운 그늘이라 시스템 바의 그림은 늘 밝게 둔다.
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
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
        val settings = getSharedPreferences("settings", MODE_PRIVATE)
        world = if (LiveWorld.fits(this)) LiveWorld(applicationContext, settings) { Log.w("Haven", "still picture from now on"); world.pause(); world = StillWorld() } else StillWorld()
        setContent {
            CompositionLocalProvider(LocalAudio provides audio, LocalStore provides store) { HavenApp(viewModel, world) }
        }
    }

    override fun onStart() { super.onStart(); audio.setForeground(true); world.resume(); extras.resume(); shop.ask() }
    override fun onStop() { audio.setForeground(false); world.pause(); super.onStop() }
    override fun onDestroy() { audio.release(); extras.close(); shop.close(); super.onDestroy() }
}
