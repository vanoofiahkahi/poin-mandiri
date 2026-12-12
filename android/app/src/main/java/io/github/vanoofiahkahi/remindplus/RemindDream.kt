package io.github.vanoofiahkahi.remindplus

import android.service.dreams.DreamService
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.vanoofiahkahi.remindplus.ui.DreamScreen
import io.github.vanoofiahkahi.remindplus.ui.RemindTheme

/** Screen saver Android: Pengaturan → Tampilan → Screen saver → remind+. Layar native, hanya baca. */
class RemindDream : DreamService(), LifecycleOwner, SavedStateRegistryOwner {
    private val reg = LifecycleRegistry(this)
    private val ssr = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = reg
    override val savedStateRegistry: SavedStateRegistry get() = ssr.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        ssr.performRestore(null)
        reg.currentState = Lifecycle.State.CREATED
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = true
        Store.boot(sync = false)
        Store.reloadForDream()
        window?.decorView?.let { it.setViewTreeLifecycleOwner(this); it.setViewTreeSavedStateRegistryOwner(this) }
        val v = ComposeView(this)
        v.setViewTreeLifecycleOwner(this); v.setViewTreeSavedStateRegistryOwner(this)
        v.setContent { RemindTheme(forceDark = true) { DreamScreen() } }
        setContentView(v)
        reg.currentState = Lifecycle.State.STARTED
    }

    override fun onDreamingStarted() { super.onDreamingStarted(); reg.currentState = Lifecycle.State.RESUMED }
    override fun onDreamingStopped() { super.onDreamingStopped(); reg.currentState = Lifecycle.State.STARTED }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); reg.currentState = Lifecycle.State.CREATED }
    override fun onDestroy() { reg.currentState = Lifecycle.State.DESTROYED; super.onDestroy() }
}
