package com.example.data

import kotlin.math.max

enum class MilestoneCategory(val label: String) {
    HEART("Heart & Blood"),
    LUNGS("Lung Repair"),
    SENSES("Senses & Energy"),
    LONG_TERM("Long-Term Health")
}

data class RecoveryMilestone(
    val id: String,
    val title: String,
    val durationLabel: String,
    val durationMs: Long,
    val category: MilestoneCategory,
    val shortSummary: String,
    val physiologyDetail: String,
    val wellnessTip: String
)

data class MilestoneProgress(
    val milestone: RecoveryMilestone,
    val progressFraction: Float,
    val remainingMs: Long,
    val unlocked: Boolean,
    val activeNext: Boolean
)

object RecoveryTimelineCatalog {
    private const val MINUTE_MS = 60_000L
    private const val HOUR_MS = 60 * MINUTE_MS
    private const val DAY_MS = 24 * HOUR_MS

    val milestones: List<RecoveryMilestone> = listOf(
        RecoveryMilestone(
            id = "m_20_min",
            title = "Normal Heart Rate & Blood Pressure",
            durationLabel = "20 Minutes",
            durationMs = 20 * MINUTE_MS,
            category = MilestoneCategory.HEART,
            shortSummary = "Pulse and blood pressure begin dropping toward healthy resting levels.",
            physiologyDetail = "Within 20 minutes of your last cigarette, nicotine's immediate vasoconstriction eases. Your resting heart rate slows, peripheral vessels relax, and hands and feet begin warming.",
            wellnessTip = "Drink a full glass of cool water and notice your shoulders relaxing."
        ),
        RecoveryMilestone(
            id = "m_8_hours",
            title = "Blood Oxygen Rebounds",
            durationLabel = "8 Hours",
            durationMs = 8 * HOUR_MS,
            category = MilestoneCategory.HEART,
            shortSummary = "Carbon monoxide levels drop by half as oxygen capacity rises.",
            physiologyDetail = "Carbon monoxide binds tightly to hemoglobin and crowds out oxygen. After 8 smoke-free hours, carbon monoxide clears rapidly and blood oxygen levels climb back toward normal.",
            wellnessTip = "Take a brisk 5-minute walk—your muscles are already receiving cleaner oxygen."
        ),
        RecoveryMilestone(
            id = "m_24_hours",
            title = "Heart Attack Risk Begins Dropping",
            durationLabel = "24 Hours",
            durationMs = 1 * DAY_MS,
            category = MilestoneCategory.HEART,
            shortSummary = "Carbon monoxide is eliminated and acute strain on your heart declines.",
            physiologyDetail = "One full smoke-free day flushes virtually all residual carbon monoxide from your bloodstream. Arterial stress decreases and the risk of sudden coronary events starts trending downward.",
            wellnessTip = "Celebrate day one! Change your usual evening routine to avoid automatic triggers."
        ),
        RecoveryMilestone(
            id = "m_48_hours",
            title = "Taste & Smell Awaken",
            durationLabel = "48 Hours",
            durationMs = 2 * DAY_MS,
            category = MilestoneCategory.SENSES,
            shortSummary = "Damaged olfactory and taste nerve endings begin regenerating.",
            physiologyDetail = "Nicotine is largely cleared from the body by 48 hours. Nerve endings dulled by smoke begin repairing, making fresh food, coffee, and crisp outdoor air noticeably richer.",
            wellnessTip = "Enjoy a flavorful meal or citrus tea and pay attention to subtle aromas."
        ),
        RecoveryMilestone(
            id = "m_72_hours",
            title = "Airways Relax & Breathing Eases",
            durationLabel = "72 Hours",
            durationMs = 3 * DAY_MS,
            category = MilestoneCategory.LUNGS,
            shortSummary = "Bronchial tubes open wider and physical nicotine withdrawal peaks.",
            physiologyDetail = "At 72 hours, bronchial tubes relax, making each breath feel fuller and less tight. Energy levels start lifting as the sharpest phase of physical withdrawal begins to subside.",
            wellnessTip = "If an urge hits around day 3, open the Breathing Exercise—it only takes 90 seconds to pass."
        ),
        RecoveryMilestone(
            id = "m_14_days",
            title = "Stronger Circulation & Stamina",
            durationLabel = "2 Weeks",
            durationMs = 14 * DAY_MS,
            category = MilestoneCategory.HEART,
            shortSummary = "Blood flow improves throughout your body, making movement easier.",
            physiologyDetail = "Two weeks without smoke measurably boosts peripheral circulation. Climbing stairs and brisk walks require less effort, and lung function starts climbing.",
            wellnessTip = "Track how much easier a short walk or flight of stairs feels this week."
        ),
        RecoveryMilestone(
            id = "m_30_days",
            title = "Lung Cilia Regenerate",
            durationLabel = "1 Month",
            durationMs = 30 * DAY_MS,
            category = MilestoneCategory.LUNGS,
            shortSummary = "Microscopic lung cleaners regrow to clear mucus and protect against infection.",
            physiologyDetail = "Tiny hair-like cilia lining your airways recover normal sweeping motion, clearing built-up residue and lowering sinus congestion, shortness of breath, and smoker's cough.",
            wellnessTip = "Stay well hydrated to help your newly active cilia clear airways smoothly."
        ),
        RecoveryMilestone(
            id = "m_90_days",
            title = "Improved Lung Capacity",
            durationLabel = "3 Months",
            durationMs = 90 * DAY_MS,
            category = MilestoneCategory.LUNGS,
            shortSummary = "Lung function can improve by up to 30% with noticeably deeper breaths.",
            physiologyDetail = "Over 3 months, airway inflammation drops dramatically and lung elasticity rebounds. Many people notice steadier breathing during exercise and deeper, more restorative sleep.",
            wellnessTip = "Try a deep 4-7-8 breath right now and feel how much deeper your lungs fill."
        ),
        RecoveryMilestone(
            id = "m_6_months",
            title = "Steadier Stress Resilience",
            durationLabel = "6 Months",
            durationMs = 180 * DAY_MS,
            category = MilestoneCategory.SENSES,
            shortSummary = "Everyday stress no longer triggers automatic cravings; airways stay calmer.",
            physiologyDetail = "Nicotine receptor density in the brain normalizes back toward non-smoker baselines, reducing baseline anxiety spikes and mucus production in the lower respiratory tract.",
            wellnessTip = "Look at how much money you've saved over 6 months—treat yourself to something meaningful."
        ),
        RecoveryMilestone(
            id = "m_1_year",
            title = "Heart Disease Risk Halved",
            durationLabel = "1 Year",
            durationMs = 365 * DAY_MS,
            category = MilestoneCategory.LONG_TERM,
            shortSummary = "Your excess risk of coronary heart disease drops to half that of a smoker.",
            physiologyDetail = "A full smoke-free year lets arterial linings heal significantly, lowering chronic vascular inflammation and cutting excess coronary heart disease risk by 50%.",
            wellnessTip = "One year of clear air—you have genuinely rewritten your long-term health trajectory."
        ),
        RecoveryMilestone(
            id = "m_5_years",
            title = "Stroke Risk Rebounds",
            durationLabel = "5 Years",
            durationMs = 5L * 365 * DAY_MS,
            category = MilestoneCategory.LONG_TERM,
            shortSummary = "Arteries widen back and stroke risk falls toward that of a non-smoker.",
            physiologyDetail = "Five years after quitting, blood vessels are much less prone to clotting and constriction. Risks of mouth, throat, and esophageal cancers are also cut roughly in half.",
            wellnessTip = "Your cardiovascular system is reaping years of compounding protection."
        ),
        RecoveryMilestone(
            id = "m_10_years",
            title = "Lung Cancer Risk Halved",
            durationLabel = "10 Years",
            durationMs = 10L * 365 * DAY_MS,
            category = MilestoneCategory.LONG_TERM,
            shortSummary = "Risk of dying from lung cancer is about half that of someone who continues smoking.",
            physiologyDetail = "A decade of smoke-free living allows widespread cellular repair across lung tissue, dramatically reducing long-term respiratory and cancer risks.",
            wellnessTip = "A decade of fresh breaths—share your journey to inspire someone else."
        )
    )

    fun evaluate(smokeFreeDurationMs: Long): List<MilestoneProgress> {
        val elapsed = max(0L, smokeFreeDurationMs)
        var foundNext = false
        return milestones.map { milestone ->
            val fraction = (elapsed.toDouble() / milestone.durationMs.toDouble())
                .toFloat()
                .coerceIn(0f, 1f)
            val unlocked = elapsed >= milestone.durationMs
            val isNext = !unlocked && !foundNext
            if (isNext) foundNext = true
            MilestoneProgress(
                milestone = milestone,
                progressFraction = fraction,
                remainingMs = max(0L, milestone.durationMs - elapsed),
                unlocked = unlocked,
                activeNext = isNext
            )
        }
    }

    fun overallRecoveryPercent(progressList: List<MilestoneProgress>): Int {
        if (progressList.isEmpty()) return 0
        val avg = progressList.sumOf { it.progressFraction.toDouble() } / progressList.size
        return (avg * 100.0).toInt().coerceIn(0, 100)
    }

    fun formatDurationCompact(durationMs: Long): String {
        val totalSeconds = max(0L, durationMs) / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            days >= 365 -> "${days / 365}y ${(days % 365) / 30}mo"
            days >= 1 -> "${days}d ${hours}h ${minutes}m"
            hours >= 1 -> "${hours}h ${minutes}m ${seconds}s"
            minutes >= 1 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    fun formatRemainingReadable(remainingMs: Long): String {
        val totalMinutes = (max(0L, remainingMs) + 59_999L) / 60_000L
        val days = totalMinutes / (60 * 24)
        val hours = (totalMinutes % (60 * 24)) / 60
        val mins = totalMinutes % 60
        return when {
            days >= 365 -> "${days / 365} yr ${(days % 365) / 30} mo left"
            days >= 1 -> "${days}d ${hours}h left"
            hours >= 1 -> "${hours}h ${mins}m left"
            else -> "${max(1L, mins)} min left"
        }
    }
}
