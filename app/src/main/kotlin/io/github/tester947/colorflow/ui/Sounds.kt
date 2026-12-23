package io.github.tester947.colorflow.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.annotation.RawRes
import io.github.tester947.colorflow.R

/** Short effects that mix with whatever the player is listening to. */
class Sounds(context: Context) {
    enum class Effect(@param:RawRes val file: Int) {
        TAP(R.raw.tap),
        CONNECT(R.raw.connect),
        WIN(R.raw.win),
        LOSE(R.raw.lose),
    }

    private val pool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val ids = Effect.entries.associateWith { pool.load(context, it.file, 1) }

    fun play(effect: Effect) {
        pool.play(ids.getValue(effect), 1f, 1f, 1, 0, 1f)
    }

    fun release() = pool.release()
}
