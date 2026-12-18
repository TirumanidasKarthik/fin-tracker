package com.fintracker.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import com.fintracker.app.data.local.BudgetDatabase
import com.fintracker.app.data.repository.SqliteBudgetRepository
import com.fintracker.app.data.repository.SqliteNetWorthRepository
import com.fintracker.app.domain.budget.BudgetPlan
import com.fintracker.app.presentation.backup.BudgetBackupCoordinator
import com.fintracker.app.presentation.budget.BudgetCommand
import com.fintracker.app.presentation.budget.BudgetController
import com.fintracker.app.presentation.budget.BudgetScreen
import com.fintracker.app.presentation.networth.NetWorthCommand
import com.fintracker.app.presentation.networth.NetWorthController
import com.fintracker.app.presentation.networth.NetWorthScreen
import com.fintracker.app.domain.networth.NetWorthSnapshot
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var executor: ExecutorService
    private lateinit var controller: BudgetController
    private lateinit var backupCoordinator: BudgetBackupCoordinator
    private lateinit var netWorthController: NetWorthController
    private val expandedBucketIds = mutableSetOf("expenses")
    private var content: FrameLayout? = null
    private var currentPlan: BudgetPlan? = null
    private var currentNetWorth: NetWorthSnapshot? = null
    private var showingNetWorth = false
    private var navigation: LinearLayout? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        executor = Executors.newSingleThreadExecutor()
        val database = BudgetDatabase(this)
        controller = BudgetController(SqliteBudgetRepository(database))
        netWorthController = NetWorthController(SqliteNetWorthRepository(database))
        backupCoordinator = BudgetBackupCoordinator(this, controller, executor, ::render)
        content = FrameLayout(this).apply {
            setOnApplyWindowInsetsListener { view, insets ->
                view.setPadding(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom,
                )
                insets
            }
        }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        navigation = createNavigation()
        updateNavigation()
        root.addView(navigation, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        setContentView(root)
        content?.requestApplyInsets()
        showLoading()
        loadPlan()
        loadNetWorth()
    }

    override fun onDestroy() {
        if (::executor.isInitialized) executor.shutdown()
        super.onDestroy()
    }

    @Deprecated("Use the activity result API when the app adopts AndroidX Activity.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        backupCoordinator.onActivityResult(requestCode, resultCode, data)
    }

    private fun loadPlan() {
        executor.execute {
            runCatching { controller.loadPlan() }
                .onSuccess { plan -> runOnUiThread { render(plan) } }
                .onFailure { error -> runOnUiThread { showError(error) } }
        }
    }

    private fun execute(command: BudgetCommand) {
        executor.execute {
            runCatching { controller.execute(command) }
                .onSuccess { plan -> runOnUiThread { render(plan) } }
                .onFailure { error -> runOnUiThread {
                    Toast.makeText(this, error.message ?: "Could not save budget changes.", Toast.LENGTH_LONG).show()
                    loadPlan()
                } }
        }
    }

    private fun execute(command: NetWorthCommand) {
        executor.execute {
            runCatching { netWorthController.execute(command) }
                .onSuccess { snapshot -> runOnUiThread { currentNetWorth = snapshot; renderCurrent() } }
                .onFailure { error -> runOnUiThread {
                    Toast.makeText(this, error.message ?: "Could not save asset changes.", Toast.LENGTH_LONG).show()
                    loadNetWorth()
                } }
        }
    }

    private fun loadNetWorth() {
        executor.execute {
            runCatching { netWorthController.load() }
                .onSuccess { snapshot -> runOnUiThread { currentNetWorth = snapshot; renderCurrent() } }
                .onFailure { error -> runOnUiThread { showError(error) } }
        }
    }

    private fun render(plan: BudgetPlan) {
        if (isFinishing || isDestroyed) return
        currentPlan = plan
        renderCurrent()
    }

    private fun renderCurrent() {
        if (isFinishing || isDestroyed) return
        val plan = currentPlan ?: return
        content?.removeAllViews()
        content?.addView(
            if (showingNetWorth) {
                currentNetWorth?.let { NetWorthScreen(this, it, plan, ::execute).createView() } ?: loadingView()
            } else {
                BudgetScreen(this, plan, expandedBucketIds, ::execute, backupCoordinator::requestExport, backupCoordinator::requestImport).createView()
            },
        )
    }

    private fun createNavigation(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setBackgroundColor(Color.rgb(245, 244, 239))
        setPadding(dp(16), dp(8), dp(16), dp(8))
        elevation = dp(8).toFloat()

        fun tab(title: String, symbol: String, netWorth: Boolean) = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            tag = netWorth
            setPadding(dp(20), dp(12), dp(20), dp(12))

            addView(TextView(this@MainActivity).apply {
                text = symbol
                textSize = 20f
                gravity = Gravity.CENTER
                tag = "icon"
            }, LinearLayout.LayoutParams(dp(24), dp(24)))
            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
                tag = "label"
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(24)).apply {
                marginStart = dp(8)
            })
            setOnClickListener { showingNetWorth = netWorth; renderCurrent(); updateNavigation() }
        }
        addView(tab("Budget", "▤", false), LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            marginEnd = dp(6)
        })
        addView(tab("Net worth", "◉", true), LinearLayout.LayoutParams(0, dp(48), 1f).apply {
            marginStart = dp(6)
        })
    }

    private fun loadingView(): View = ProgressBar(this)

    private fun updateNavigation() {
        navigation?.let { bar ->
            (0 until bar.childCount).forEach { index ->
                val tab = bar.getChildAt(index) as? LinearLayout ?: return@forEach
                val selected = (tab.tag as? Boolean) == showingNetWorth
                tab.background = GradientDrawable().apply {
                    setColor(if (selected) Color.rgb(220, 237, 228) else Color.TRANSPARENT)
                    cornerRadius = dp(18).toFloat()
                }
                val foreground = if (selected) Color.rgb(36, 102, 82) else Color.rgb(105, 119, 114)
                (0 until tab.childCount).forEach { childIndex ->
                    (tab.getChildAt(childIndex) as? TextView)?.setTextColor(foreground)
                }
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun showLoading() {
        val frame = FrameLayout(this)
        frame.setBackgroundColor(android.graphics.Color.rgb(245, 244, 239))
        frame.addView(
            ProgressBar(this),
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER),
        )
        content?.addView(frame)
    }

    private fun showError(error: Throwable) {
        if (isFinishing || isDestroyed) return
        content?.removeAllViews()
        val message = TextView(this).apply {
            text = "Could not open your local budget.\n${error.message ?: "Please try again."}"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(48, 32, 48, 32)
        }
        content?.addView(message, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        ))
    }
}
