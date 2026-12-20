package com.abekazuki.koelog.screenshot

import android.os.Looper
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.abekazuki.koelog.core.model.RecordKind
import com.abekazuki.koelog.core.ui.theme.KoeLogTheme
import com.abekazuki.koelog.feature.analytics.data.export.CsvFileExporter
import com.abekazuki.koelog.feature.analytics.ui.AnalyticsScreen
import com.abekazuki.koelog.feature.analytics.ui.AnalyticsViewModel
import com.abekazuki.koelog.feature.history.ui.HistoryScreen
import com.abekazuki.koelog.feature.history.ui.HistoryViewModel
import com.abekazuki.koelog.feature.history.ui.SessionDetailScreen
import com.abekazuki.koelog.feature.history.ui.SessionDetailViewModel
import com.abekazuki.koelog.feature.record.ui.RecordScreen
import com.abekazuki.koelog.feature.record.ui.RecordViewModel
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

/**
 * 主要な画面を固定データで描き、基準画像（src/test/screenshots）と比べる。
 * - 基準を作り直す: ./gradlew recordRoborazziDebug
 * - 比べる（CI）:     ./gradlew verifyRoborazziDebug
 * 見た目を意図して変えたときは基準を作り直し、差分の画像を人が見てからコミットする。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = { ScreenshotData.today }

    /**
     * Mac と Linux（CI）で、曲線や斜めの線の縁（アンチエイリアス）がわずかに違う。
     * 「違うピクセルを全体の何%まで許す」だと1文字の変更（全体の約0.06%）まで見逃すので、
     * 1ピクセルのずれ（hShift・vShift）と、わずかな色の差（maxDistance）だけを許す。
     */
    private val options = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(
            imageComparator = SimpleImageComparator(maxDistance = 0.05f, hShift = 1, vShift = 1)
        )
    )

    private val noExport = object : CsvFileExporter {
        override suspend fun export(csv: String, fileName: String): String = error("スクショでは書き出さない")
    }

    /** 検索語の debounce（200ms）などの遅延を進めてから撮る。進めないと、読み込み前の空の画面が写る */
    private fun capture(name: String) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options)
    }

    @Test
    fun 記録画面_新規() {
        val viewModel = RecordViewModel(ScreenshotFakeRepository(ScreenshotData.sessions))
        viewModel.updateDate(ScreenshotData.today)
        compose.setContent { KoeLogTheme { RecordScreen(viewModel, SnackbarHostState()) } }
        capture("record_new")
    }

    @Test
    fun 履歴一覧() {
        val viewModel = HistoryViewModel(ScreenshotFakeRepository(ScreenshotData.sessions), today)
        compose.setContent { KoeLogTheme { HistoryScreen(viewModel, onSessionClick = {}) } }
        capture("history_list")
    }

    @Test
    fun 履歴一覧_記録なし() {
        val viewModel = HistoryViewModel(ScreenshotFakeRepository(), today)
        compose.setContent { KoeLogTheme { HistoryScreen(viewModel, onSessionClick = {}) } }
        capture("history_empty")
    }

    @Test
    fun 履歴一覧_種類で絞り込み() {
        val viewModel = HistoryViewModel(ScreenshotFakeRepository(ScreenshotData.sessions), today)
        viewModel.toggleRecordKind(RecordKind.VOICE)
        compose.setContent { KoeLogTheme { HistoryScreen(viewModel, onSessionClick = {}) } }
        capture("history_filter_voice")
    }

    @Test
    fun 履歴詳細_全部ある日() {
        val viewModel = SessionDetailViewModel(ScreenshotFakeRepository(ScreenshotData.sessions), ScreenshotData.mixedSession.id)
        compose.setContent { KoeLogTheme { SessionDetailScreen(viewModel, onBack = {}, onEdit = {}) } }
        capture("detail_mixed")
    }

    @Test
    fun 履歴詳細_発声だけの日() {
        val viewModel = SessionDetailViewModel(ScreenshotFakeRepository(ScreenshotData.sessions), ScreenshotData.voiceOnlySession.id)
        compose.setContent { KoeLogTheme { SessionDetailScreen(viewModel, onBack = {}, onEdit = {}) } }
        capture("detail_voice_only")
    }

    @Test
    fun 分析画面() {
        val viewModel = AnalyticsViewModel(ScreenshotFakeRepository(ScreenshotData.sessions), noExport, today, Dispatchers.Unconfined)
        compose.setContent { KoeLogTheme { AnalyticsScreen(viewModel, SnackbarHostState()) } }
        capture("analytics")
    }

    @Test
    fun 分析画面_記録なし() {
        val viewModel = AnalyticsViewModel(ScreenshotFakeRepository(), noExport, today, Dispatchers.Unconfined)
        compose.setContent { KoeLogTheme { AnalyticsScreen(viewModel, SnackbarHostState()) } }
        capture("analytics_empty")
    }
}
