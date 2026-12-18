package com.fintracker.app.presentation.networth

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.ScrollView
import android.widget.TextView
import com.fintracker.app.domain.budget.BudgetPlan
import com.fintracker.app.domain.budget.MoneyAmount
import com.fintracker.app.domain.networth.NetWorthAsset
import com.fintracker.app.domain.networth.NetWorthCategory
import com.fintracker.app.domain.networth.NetWorthSnapshot
import com.fintracker.app.domain.networth.NetWorthSchedule
import java.util.Calendar
import java.util.Locale
import kotlin.math.min

class NetWorthScreen(
    private val context: Context,
    private val snapshot: NetWorthSnapshot,
    private val plan: BudgetPlan,
    private val onCommand: (NetWorthCommand) -> Unit,
) {
    private val ink = Color.rgb(35, 49, 47)
    private val muted = Color.rgb(105, 119, 114)
    private val green = Color.rgb(36, 102, 82)
    private val pageBackground = Color.rgb(245, 244, 239)
    private val surface = Color.WHITE
    private val outline = Color.rgb(224, 229, 222)
    private val maturedInk = Color.rgb(143, 73, 17)
    private val maturedFill = Color.rgb(255, 239, 215)

    fun createView(): View {
        val pageWidth = min(760, (context.resources.displayMetrics.widthPixels / context.resources.displayMetrics.density).toInt() - 32).coerceAtLeast(280)
        val page = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(30)) }
        page.addView(label("FIN TRACKER", 12f, green, Typeface.BOLD))
        page.addView(label("Net worth", 30f, ink, Typeface.BOLD), margins(top = 10))
        page.addView(label("Track your savings and investments by account.", 15f, muted), margins(top = 6))
        page.addView(summaryCard(), margins(top = 22, width = LinearLayout.LayoutParams.MATCH_PARENT))

        val monthlyExpenses = plan.buckets.firstOrNull { it.id == "expenses" }?.plannedAmountInPaise ?: 0L
        page.addView(referenceCard(monthlyExpenses), margins(top = 12, width = LinearLayout.LayoutParams.MATCH_PARENT))
        page.addView(label("Assets", 21f, ink, Typeface.BOLD), margins(top = 26, bottom = 8))
        NetWorthCategory.entries.forEach { category ->
            page.addView(categoryCard(category), margins(top = 10, width = LinearLayout.LayoutParams.MATCH_PARENT))
        }
        page.addView(label("Your assets are stored on this phone only.", 13f, muted, gravity = Gravity.CENTER), margins(top = 20, width = LinearLayout.LayoutParams.MATCH_PARENT))

        val centered = FrameLayout(context).apply {
            addView(page, FrameLayout.LayoutParams(dp(pageWidth), FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        }
        return FrameLayout(context).apply {
            setBackgroundColor(pageBackground)
            addView(ScrollView(context).apply { isFillViewport = true; clipToPadding = false; addView(centered) }, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
    }

    private fun summaryCard(): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(18), dp(20), dp(18))
        background = rounded(green, 24)
        addView(label("TOTAL ASSETS", 12f, Color.rgb(224, 241, 229), Typeface.BOLD))
        addView(label(MoneyAmount.formatRupees(snapshot.totalInPaise), 30f, Color.WHITE, Typeface.BOLD), margins(top = 6))
        addView(label("${snapshot.assets.size} ${if (snapshot.assets.size == 1) "holding" else "holdings"}", 14f, Color.rgb(224, 241, 229)), margins(top = 4))
    }

    private fun referenceCard(monthly: Long): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        background = rounded(surface, 18, outline)
        addView(label("Expense reference", 15f, ink, Typeface.BOLD))
        addView(label("Based on planned amounts in your Expenses bucket.", 12f, muted), margins(top = 4))
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(label("Monthly", 14f, muted), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(label(MoneyAmount.formatRupees(monthly), 14f, ink, Typeface.BOLD))
        addView(row, margins(top = 12, width = LinearLayout.LayoutParams.MATCH_PARENT))
        val annual = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        annual.addView(label("12 months", 14f, muted), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        annual.addView(label(MoneyAmount.formatRupees(monthly * 12), 14f, ink, Typeface.BOLD))
        addView(annual, margins(top = 7, width = LinearLayout.LayoutParams.MATCH_PARENT))
    }

    private fun categoryCard(category: NetWorthCategory): View {
        val assets = snapshot.assetsIn(category)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = rounded(surface, 18, outline)
            val header = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val titles = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            titles.addView(label(category.displayName, 17f, ink, Typeface.BOLD))
            titles.addView(label(MoneyAmount.formatRupees(snapshot.totalFor(category)), 14f, green, Typeface.BOLD), margins(top = 3))
            header.addView(titles, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            header.addView(action("+ Add") { showAssetDialog(category, null) })
            addView(header)
            if (assets.isEmpty()) addView(label("No ${category.displayName.lowercase()} added yet.", 13f, muted), margins(top = 12))
            assets.forEach { asset ->
                addView(assetRow(asset), margins(top = 12, width = LinearLayout.LayoutParams.MATCH_PARENT))
            }
        }
    }

    private fun assetRow(asset: NetWorthAsset): View = LinearLayout(context).apply {
        val matured = asset.isMatured()
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = rounded(if (matured) maturedFill else pageBackground, 12)
        val details = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        details.addView(label(asset.name, 14f, ink, Typeface.BOLD))
        val scheduleDetails = if (asset.startDate != null && asset.tenureMonths != null) {
            val maturity = asset.maturityDate?.let(NetWorthSchedule::displayDate).orEmpty()
            "${NetWorthSchedule.displayDate(asset.startDate)} · ${formatTenure(asset.tenureMonths)} · Matures $maturity"
        } else asset.category.displayName
        val subtitle = listOf(asset.purpose, scheduleDetails).filter(String::isNotBlank).joinToString(" · ")
        if (subtitle.isNotBlank()) details.addView(label(subtitle, 11f, muted), margins(top = 3))
        if (asset.category == NetWorthCategory.RECURRING_DEPOSITS && asset.monthlyContributionInPaise != null) {
            val count = asset.installmentCount()
            val total = asset.tenureMonths ?: 0
            details.addView(
                label("${MoneyAmount.formatRupees(asset.monthlyContributionInPaise)} monthly · $count/$total deposits (excl. interest)", 11f, muted),
                margins(top = 3),
            )
        }
        if (matured) details.addView(label("MATURED · review this deposit", 11f, maturedInk, Typeface.BOLD), margins(top = 5))
        details.addView(label(MoneyAmount.formatRupees(asset.currentValueInPaise()), 14f, green, Typeface.BOLD), margins(top = 5))
        addView(details, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            addView(action(if (matured) "Update" else "Edit") { showAssetDialog(asset.category, asset) })
            addView(action("Delete") { confirmDelete(asset) }, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { marginStart = dp(4) })
        }
        addView(actions, margins(top = 4, width = LinearLayout.LayoutParams.MATCH_PARENT))
    }

    private fun showAssetDialog(category: NetWorthCategory, existing: NetWorthAsset?) {
        val name = input("Account, bank or company", existing?.name.orEmpty())
        val purpose = input("Purpose (optional)", existing?.purpose.orEmpty())
        val isFixedDeposit = category == NetWorthCategory.FIXED_DEPOSITS
        val isRecurringDeposit = category == NetWorthCategory.RECURRING_DEPOSITS
        val amountHint = if (isRecurringDeposit) "Opening balance in ₹" else "Amount in ₹"
        val amountValue = existing?.let { MoneyAmount.toInputRupees(it.amountInPaise) }
            ?: if (isRecurringDeposit) "0" else ""
        val amount = input(amountHint, amountValue.orEmpty(), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val monthlyContribution = if (isRecurringDeposit) input(
            "Monthly deposit in ₹",
            existing?.monthlyContributionInPaise?.let(MoneyAmount::toInputRupees).orEmpty(),
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL,
        ) else null
        var startDateValue = existing?.startDate ?: NetWorthSchedule.today()
        val startDateButton = TextView(context).apply {
            textSize = 15f
            setTextColor(ink)
            setPadding(dp(12), dp(13), dp(12), dp(13))
            background = rounded(pageBackground, 10)
            setOnClickListener {
                val date = NetWorthSchedule.parseDate(startDateValue)
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        startDateValue = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                        text = "Start date · ${NetWorthSchedule.displayDate(startDateValue)}"
                    },
                    date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH),
                ).show()
            }
        }.apply { text = "Start date · ${NetWorthSchedule.displayDate(startDateValue)}" }

        val tenureChoices = listOf(6, 12, 18, 24, 36, 60, 120)
        val tenureLabels = tenureChoices.map(::formatTenure) + "Custom months"
        val selectedTenureIndex = existing?.tenureMonths?.let { months ->
            tenureChoices.indexOf(months).takeIf { it >= 0 } ?: tenureChoices.size
        } ?: tenureChoices.indexOf(12)
        val tenureSpinner = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, tenureLabels)
            setSelection(selectedTenureIndex)
        }
        val customTenure = input(
            "Tenure in months",
            existing?.tenureMonths?.takeUnless { it in tenureChoices }?.toString() ?: "",
            InputType.TYPE_CLASS_NUMBER,
        ).apply { visibility = if (tenureSpinner.selectedItemPosition == tenureChoices.size) View.VISIBLE else View.GONE }
        tenureSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                customTenure.visibility = if (position == tenureChoices.size) View.VISIBLE else View.GONE
            }
        }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(4), dp(22), dp(2))
            addView(name, margins(width = LinearLayout.LayoutParams.MATCH_PARENT))
            addView(purpose, margins(top = 8, width = LinearLayout.LayoutParams.MATCH_PARENT))
            addView(
                label(if (isRecurringDeposit) "Opening balance in ₹" else "Deposit amount in ₹", 12f, muted),
                margins(top = 8, bottom = 2),
            )
            addView(amount, margins(top = 8, width = LinearLayout.LayoutParams.MATCH_PARENT))
            if (isFixedDeposit || isRecurringDeposit) {
                addView(label("Deposit schedule", 13f, muted, Typeface.BOLD), margins(top = 12, bottom = 5))
                addView(startDateButton, margins(width = LinearLayout.LayoutParams.MATCH_PARENT))
                addView(tenureSpinner, margins(top = 8, width = LinearLayout.LayoutParams.MATCH_PARENT))
                addView(customTenure, margins(top = 8, width = LinearLayout.LayoutParams.MATCH_PARENT))
            }
            monthlyContribution?.let {
                addView(label("Monthly deposit in ₹", 12f, muted), margins(top = 8, bottom = 2))
                addView(it, margins(width = LinearLayout.LayoutParams.MATCH_PARENT))
            }
        }
        val dialog = AlertDialog.Builder(context).setTitle(if (existing == null) "Add ${category.displayName.lowercase()}" else "Edit asset")
            .setView(ScrollView(context).apply { addView(form) }).setNegativeButton("Cancel", null).setPositiveButton("Save", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val parsed = MoneyAmount.parseRupeesToPaise(amount.text.toString())
                val tenure = if (!isFixedDeposit && !isRecurringDeposit) null else if (tenureSpinner.selectedItemPosition == tenureChoices.size) {
                    customTenure.text.toString().toIntOrNull()
                } else tenureChoices.getOrNull(tenureSpinner.selectedItemPosition)
                val parsedMonthly = monthlyContribution?.let { MoneyAmount.parseRupeesToPaise(it.text.toString()) }
                when {
                    name.text.toString().isBlank() -> name.error = "Enter an account, bank or company."
                    parsed == null -> amount.error = "Enter a valid non-negative amount."
                    (isFixedDeposit || isRecurringDeposit) && tenure == null -> customTenure.error = "Choose a valid tenure in months."
                    (isFixedDeposit || isRecurringDeposit) && tenure !in 1..NetWorthSchedule.MAX_TENURE_MONTHS -> customTenure.error = "Tenure must be from 1 to ${NetWorthSchedule.MAX_TENURE_MONTHS} months."
                    isRecurringDeposit && parsedMonthly == null -> monthlyContribution?.error = "Enter a valid monthly deposit."
                    else -> {
                        val purposeText = purpose.text.toString()
                        onCommand(if (existing == null) NetWorthCommand.AddAsset(
                            category, name.text.toString(), purposeText, parsed,
                            startDate = startDateValue.takeIf { isFixedDeposit || isRecurringDeposit },
                            tenureMonths = tenure,
                            monthlyContributionInPaise = parsedMonthly,
                        ) else NetWorthCommand.UpdateAsset(
                            existing.id, name.text.toString(), purposeText, parsed,
                            startDate = startDateValue.takeIf { isFixedDeposit || isRecurringDeposit },
                            tenureMonths = tenure,
                            monthlyContributionInPaise = parsedMonthly,
                        ))
                        dialog.dismiss()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun confirmDelete(asset: NetWorthAsset) {
        AlertDialog.Builder(context).setTitle("Delete ${asset.name}?").setMessage("This removes the asset from your local net worth list.")
            .setNegativeButton("Cancel", null).setPositiveButton("Delete") { _, _ -> onCommand(NetWorthCommand.DeleteAsset(asset.id)) }.show()
    }

    private fun input(hintText: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(context).apply {
        hint = hintText; setSingleLine(true); inputType = type; textSize = 16f; setText(value)
    }

    private fun action(title: String, onClick: () -> Unit) = TextView(context).apply {
        text = title; textSize = 12f; setTextColor(green); typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(8), dp(10), dp(8), dp(10)); setOnClickListener { onClick() }
    }

    private fun label(value: String, size: Float, color: Int, style: Int = Typeface.NORMAL, gravity: Int = Gravity.START) = TextView(context).apply {
        text = value; textSize = size; setTextColor(color); typeface = Typeface.create(Typeface.DEFAULT, style); this.gravity = gravity
    }

    private fun rounded(fill: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(radius).toFloat(); stroke?.let { setStroke(dp(1), it) }
    }

    private fun margins(top: Int = 0, bottom: Int = 0, width: Int = LinearLayout.LayoutParams.WRAP_CONTENT) = LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        topMargin = dp(top); bottomMargin = dp(bottom)
    }

    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()

    private fun formatTenure(months: Int): String = when {
        months == 12 -> "1 year"
        months > 12 && months % 12 == 0 -> "${months / 12} years"
        else -> "$months months"
    }
}
