package com.example.data

enum class CravingContext(val label: String) {
    CRAVING_NOW("Craving Now"),
    STRESS("Stress"),
    AFTER_MEAL("After Meal"),
    COFFEE("Coffee Break"),
    SOCIAL("Social"),
    BOREDOM("Boredom")
}

data class MotivationalBoost(
    val headline: String,
    val message: String,
    val microAction: String,
    val scienceNote: String,
    val context: CravingContext
)

object MotivationalEngine {
    private data class Template(
        val context: CravingContext,
        val headline: String,
        val body: (smokeFree: String, avoided: Long, saved: String, nextMilestone: String) -> String,
        val microAction: String,
        val scienceNote: String
    )

    private val templates = listOf(
        Template(
            CravingContext.CRAVING_NOW,
            "This wave peaks in 3 minutes",
            { sf, avoided, saved, next ->
                "You've already built $sf of clean breathing and protected your lungs from $avoided cigarettes. Every urge crests and fades whether you smoke or not—stay with it until $next."
            },
            "Take 3 slow breaths, exhale longer than you inhale, and unclench your jaw.",
            "Acute nicotine cravings physiologically peak and drop within 3 to 5 minutes."
        ),
        Template(
            CravingContext.CRAVING_NOW,
            "Protect the progress you earned",
            { sf, avoided, saved, _ ->
                "You've kept $saved in your pocket and stayed clear for $sf. One cigarette won't give relief—it only resets the withdrawal clock."
            },
            "Drink a cold glass of water slowly and stretch both arms overhead for 15 seconds.",
            "Each resisted craving weakens the neural cue-craving loop in your brain."
        ),
        Template(
            CravingContext.CRAVING_NOW,
            "Delay by just ten minutes",
            { _, avoided, _, next ->
                "You don't have to fight forever—just win the next 10 minutes. You've already skipped $avoided cigarettes on your way to $next."
            },
            "Switch rooms or step near an open window and name 3 things you can hear.",
            "Delaying a craving gives your prefrontal cortex time to override automatic habit circuits."
        ),
        Template(
            CravingContext.STRESS,
            "Smoking borrows calm, then charges interest",
            { sf, _, _, _ ->
                "Stress feels loud right now, and you've held steady for $sf. Nicotine actually raises heart rate and cortisol—real calm comes from your breath, not smoke."
            },
            "Drop your shoulders, inhale for 4 seconds, and sigh out slowly for 7 seconds.",
            "Long exhales activate the vagus nerve and lower heart rate within 30 seconds."
        ),
        Template(
            CravingContext.STRESS,
            "You can carry this moment without smoke",
            { _, avoided, saved, next ->
                "Skipping $avoided cigarettes and saving $saved proves your resilience. Let your nervous system settle so you stay on track for $next."
            },
            "Roll your shoulders back 5 times and splash cool water on your wrists.",
            "Former smokers consistently report lower baseline stress than active smokers after 4 weeks."
        ),
        Template(
            CravingContext.STRESS,
            "Give your mind a 60-second reset",
            { sf, _, _, _ ->
                "After $sf smoke-free, your blood vessels are finally relaxing. Don't trade genuine calm for a 5-minute chemical spike."
            },
            "Play one round of Clear the Mist right here to shift your focus completely.",
            "Brief visual-motor focus tasks interrupt craving imagery in working memory."
        ),
        Template(
            CravingContext.AFTER_MEAL,
            "Rewrite the post-meal ritual",
            { sf, avoided, _, _ ->
                "After-meal urges are pure habit memory—not real need. With $sf clear and $avoided cigarettes avoided, you're teaching your brain a fresher ending to every meal."
            },
            "Brush your teeth, chew mint gum, or sip warm peppermint tea right away.",
            "Changing oral sensation immediately breaks the conditioned post-meal smoking cue."
        ),
        Template(
            CravingContext.AFTER_MEAL,
            "Your taste buds are coming back alive",
            { _, _, saved, next ->
                "Keep your palate clean and your $saved growing. You're moving steadily toward $next, where food tastes richer without ash."
            },
            "Stand up from the table immediately and take a brief 2-minute stroll.",
            "Physical movement right after eating redirects dopamine and breaks routine inertia."
        ),
        Template(
            CravingContext.COFFEE,
            "Same favorite cup, brand new freedom",
            { sf, avoided, _, _ ->
                "Coffee + smoke was just a paired routine. You've already stayed clear for $sf and skipped $avoided cigarettes—enjoy the aroma of coffee on its own."
            },
            "Hold your mug with both hands or switch to a different chair while you sip.",
            "Altering one small environmental detail weakens cue-triggered urges dramatically."
        ),
        Template(
            CravingContext.COFFEE,
            "Cleaner caffeine, steadier energy",
            { _, _, saved, next ->
                "Without smoke speeding up caffeine breakdown, your coffee actually works better! You've saved $saved on your way to $next."
            },
            "Pair your cup with a glass of water and take 4 slow breaths between sips.",
            "Smoking accelerates liver enzymes that clear caffeine; quitting makes energy steadier."
        ),
        Template(
            CravingContext.SOCIAL,
            "Stand tall in your new identity",
            { sf, avoided, _, _ ->
                "Being around smoke can spark instant echoes, yet you've already walked past $avoided cigarettes in $sf. You are someone who chooses clear lungs."
            },
            "Keep a cold drink in your hand and step slightly upwind for a fresh breath.",
            "Visualizing yourself as a non-smoker strengthens long-term quit confidence."
        ),
        Template(
            CravingContext.SOCIAL,
            "You're not missing out—you're opting out",
            { _, _, saved, next ->
                "You get the conversation, the laughter, the $saved saved, and $next—without the cough or smell."
            },
            "Text a supportive friend or step inside for 2 minutes until the cue passes.",
            "Social cravings fade sharply once you survive two or three gatherings smoke-free."
        ),
        Template(
            CravingContext.BOREDOM,
            "Restless hands just need a better cue",
            { sf, avoided, _, _ ->
                "Boredom often masquerades as a craving. You've protected $sf of recovery and skipped $avoided cigarettes—give your hands a 60-second job."
            },
            "Jump into the Clear the Mist game or squeeze a stress ball for 30 seconds.",
            "Engaging fine motor focus replaces the hand-to-mouth motor habit."
        ),
        Template(
            CravingContext.BOREDOM,
            "Turn idle minutes into recovery momentum",
            { _, _, saved, next ->
                "Every idle minute you stay smoke-free adds to your $saved saved and brings $next closer."
            },
            "Stand up, stretch your calves and back, and refill your water bottle.",
            "Light physical movement releases natural endorphins within two minutes."
        )
    )

    fun generate(
        context: CravingContext,
        smokeFreeLabel: String,
        cigsAvoided: Long,
        moneySavedLabel: String,
        nextMilestoneLabel: String,
        seedIndex: Int
    ): MotivationalBoost {
        val matching = templates.filter { it.context == context }
        val pool = if (matching.isNotEmpty()) matching else templates
        val chosen = pool[Math.floorMod(seedIndex, pool.size)]
        return MotivationalBoost(
            headline = chosen.headline,
            message = chosen.body(smokeFreeLabel, cigsAvoided, moneySavedLabel, nextMilestoneLabel),
            microAction = chosen.microAction,
            scienceNote = chosen.scienceNote,
            context = context
        )
    }
}
