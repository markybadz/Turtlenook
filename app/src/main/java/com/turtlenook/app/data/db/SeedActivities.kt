package com.turtlenook.app.data.db

import com.turtlenook.app.domain.ActivityCategory as C
import com.turtlenook.app.domain.InteractiveKind as K

/**
 * Built-in calming activities. Content is written in our own words, informed by common
 * calm-down-box, sensory and coping-skills practice (deep pressure, heavy work, fidgets,
 * quiet spaces, visual "sensory bottle", finger-trace breathing, comfort objects).
 *
 * Child text is short, concrete and invitational ("You can..."), never a command to comply.
 * Parent tips explain when an activity may or may not suit a child.
 */
object SeedActivities {

    data class Seed(
        val key: String,
        val title: String,
        val childText: String,
        val parentTip: String,
        val emoji: String,
        val category: C,
        val kind: K = K.NONE,
        /** Switched on for a new child. Everything else is available but off until a parent turns it on. */
        val onByDefault: Boolean = false,
    )

    val all: List<Seed> = listOf(
        Seed(
            "bubble_breathing", "Bubble breathing",
            "Watch the bubble get big and small. You can breathe with it if you want.",
            "Breathing is always optional. Many children cannot use breathing while very upset. " +
                "Practise it together on calm days first, then offer it, never insist.",
            "🫧", C.BREATHING, K.BREATHING_BUBBLE, onByDefault = true,
        ),
        Seed(
            "glitter_jar", "Glitter jar",
            "Tap to shake the jar. Watch the sparkles slowly fall down.",
            "A digital version of a sensory bottle. Watching slow movement can help some children settle. " +
                "Turn on 'reduce motion' if movement is too much for your child.",
            "✨", C.VISUAL, K.GLITTER_JAR, onByDefault = true,
        ),
        Seed(
            "trace_eight", "Trace the loop",
            "Follow the dot around the big loop with your finger.",
            "Slow finger tracing gives the hands and eyes one simple thing to do. " +
                "Some children like to breathe in on one side and out on the other.",
            "♾️", C.VISUAL, K.TRACE_EIGHT,
        ),
        Seed(
            "soft_sound", "Soft sound",
            "Listen to a soft, steady sound.",
            "Plays a gentle, steady 'whoosh' generated on the phone. It only works when you turn on " +
                "sounds in Sensory settings. Start at a low volume.",
            "🌊", C.MUSIC, K.SOFT_SOUND,
        ),
        Seed(
            "comfort_object", "My comfort thing",
            "Go and get your favourite thing. Hold it close.",
            "Add the name of your child's comfort object in their profile so Calm Mode can remind them of it.",
            "🧸", C.COMFORT, onByDefault = true,
        ),
        Seed(
            "big_hug", "Big hug for me",
            "Wrap your arms around yourself and squeeze tight.",
            "A self-hug gives deep pressure without needing anyone to touch your child. " +
                "Never insist on physical contact during distress.",
            "🤗", C.PRESSURE, onByDefault = true,
        ),
        Seed(
            "squeeze_pillow", "Squeeze a pillow",
            "Squeeze a soft pillow as hard as you like.",
            "Squeezing or pressing gives strong body feedback that many children find settling.",
            "☁️", C.PRESSURE,
        ),
        Seed(
            "heavy_blanket", "Cosy blanket",
            "Wrap up in your cosy blanket.",
            "Some children like the feeling of a heavy or tightly wrapped blanket. Always let your child " +
                "unwrap themselves, and follow product safety guidance for weighted items.",
            "🛌", C.PRESSURE,
        ),
        Seed(
            "headphones", "Make it quieter",
            "Put on your headphones or ear muffs.",
            "Ear defenders or noise-cancelling headphones can lower sound overload quickly. " +
                "Keep a pair where your child can always reach them.",
            "🎧", C.QUIET, onByDefault = true,
        ),
        Seed(
            "quiet_place", "Quiet place",
            "Go to your quiet place. You can stay there until you feel ready.",
            "A calm-down space works best when it is set up ahead of time, is always allowed, and is " +
                "never used as a punishment.",
            "⛺", C.QUIET, onByDefault = true,
        ),
        Seed(
            "dim_lights", "Softer lights",
            "Make the lights low and soft.",
            "Dimming lights or closing curtains can reduce visual overload.",
            "🌙", C.QUIET,
        ),
        Seed(
            "wall_push", "Push the wall",
            "Push the wall with both hands, really hard. Then rest.",
            "'Heavy work' (pushing, pulling, carrying) gives strong muscle input that can be calming.",
            "🧱", C.MOVEMENT,
        ),
        Seed(
            "animal_walk", "Animal walk",
            "Walk like a bear or a crab across the room.",
            "Big body movement can help release energy. Make sure there is space and nothing to trip on.",
            "🐻", C.MOVEMENT,
        ),
        Seed(
            "jump_bounce", "Jump or bounce",
            "Jump up and down, or bounce on a ball.",
            "Some children need to move to calm down. Movement and safe stimming are okay.",
            "🦘", C.MOVEMENT,
        ),
        Seed(
            "rocking", "Rock gently",
            "Rock slowly forward and back.",
            "Rocking is a common, healthy way for autistic children to self-soothe. It does not need to be stopped.",
            "🪑", C.MOVEMENT,
        ),
        Seed(
            "fidget", "Fidget time",
            "Squish, twist or spin your fidget.",
            "Fidget toys, putty or a stress ball give the hands something to do. Keep a few in a calm-down box.",
            "🖐️", C.FIDGET,
        ),
        Seed(
            "tear_paper", "Tear paper",
            "Tear some scrap paper into little pieces.",
            "Tearing paper is a safe way to let out big energy through the hands.",
            "📄", C.FIDGET,
        ),
        Seed(
            "favourite_music", "My music",
            "Listen to a song you like.",
            "Familiar music, often with headphones, can be soothing. Let your child choose.",
            "🎵", C.MUSIC,
        ),
        Seed(
            "notice_things", "Look around",
            "Find 3 things you can see. What colour are they?",
            "Noticing simple things nearby can help a child come back to the present. Best when a little upset, not at peak distress.",
            "👀", C.VISUAL,
        ),
        Seed(
            "cool_water", "Cool drink",
            "Have a little sip of cool water.",
            "A cool drink or sucking through a straw can be settling for some children.",
            "💧", C.COMFORT,
        ),
        Seed(
            "weighted_blanket", "Weighted blanket",
            "Lie under your heavy blanket. You can push it off any time.",
            "Deep pressure can feel calming. Ask your child's occupational therapist (OT) about the right size " +
                "and weight. Never over the face or head, never for sleep unless your OT says so, never for very " +
                "young children, and your child must always be able to remove it alone.",
            "🛏️", C.PRESSURE,
        ),
        Seed(
            "blanket_burrito", "Blanket burrito",
            "Roll up snug in a blanket like a burrito. Your head stays out.",
            "A firm wrap gives all-over pressure. Head and face always stay out, your child decides how tight, " +
                "and they can unroll whenever they want. Stay nearby.",
            "🌯", C.PRESSURE,
        ),
        Seed(
            "pillow_sandwich", "Pillow sandwich",
            "Lie between two big pillows. A grown-up can press gently if you want.",
            "Lie your child between two cushions or pillows and press gently on the top one, only if they ask. " +
                "Keep the head and face uncovered, stop the moment they say so, and let them crawl out any time.",
            "🥪", C.PRESSURE,
        ),
        Seed(
            "compression_vest", "Snug vest",
            "Put on your snug vest. It feels like a gentle hug.",
            "A compression vest or snug top can give steady pressure. Use one your OT recommends, check it is " +
                "not too tight (breathing must be easy), limit wear time as advised, and let your child take it off whenever they want.",
            "🦺", C.PRESSURE,
        ),
        Seed(
            "compression_socks", "Snug socks or leggings",
            "Pull on your snug socks or leggings.",
            "Compression socks, leggings or a lycra body sock give gentle pressure some children like. Follow your " +
                "OT's advice on fit and time, and check skin and circulation afterwards.",
            "🧦", C.PRESSURE,
        ),
        Seed(
            "firm_hug", "Firm hug (if I want one)",
            "If you want, ask a grown-up for a big, firm hug.",
            "Only when your child asks or clearly says yes. Never hug a child who does not want touch, and let go " +
                "as soon as they wriggle or say stop. Some children like a side hug or back pressure instead.",
            "🫂", C.PRESSURE,
        ),
        Seed(
            "lap_pad", "Heavy lap pad",
            "Put your heavy lap pad on your legs.",
            "A weighted lap pad gives pressure without covering the body, useful at a table or in the car. Ask your OT about the weight.",
            "🧸", C.PRESSURE,
        ),
        Seed(
            "comfort_snack", "Comfort snack",
            "You can have your comfort snack or drink.",
            "A familiar snack or drink can be soothing for some children. Offer it as comfort, not as a " +
                "reward for calming down or a deal to stop. Pick something safe for your child (allergies, " +
                "choking) and easy to have ready. Add the snack's name in your child's profile.",
            "🍎", C.COMFORT,
        ),
        Seed(
            "favourite_video", "Watch a video",
            "Watch one of your favourite videos.",
            "Add videos that are already saved on this phone in Sensory settings, under Favourite videos. " +
                "Nothing is streamed or downloaded. You can set a time limit; a soft bar shows the time left " +
                "and the video stops gently. Calm, familiar videos usually work best. Video sound follows the phone's volume.",
            "📺", C.VISUAL, K.VIDEO,
        ),
    )

    fun toEntities(): List<CalmingActivityEntity> = all.map {
        CalmingActivityEntity(
            seedKey = it.key,
            title = it.title,
            childText = it.childText,
            parentTip = it.parentTip,
            emoji = it.emoji,
            category = it.category.name,
            interactiveKind = it.kind.name,
        )
    }

    fun isOnByDefault(seedKey: String?): Boolean = all.firstOrNull { it.key == seedKey }?.onByDefault ?: false
}
