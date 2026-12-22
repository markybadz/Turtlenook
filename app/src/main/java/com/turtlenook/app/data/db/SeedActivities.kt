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
            "soft_sound", "Music and sounds",
            "Listen to calm music or a soft sound, if you want one.",
            "Calm tunes (including Brahms' Lullaby, Twinkle Twinkle and Satie's Gymnopédie) and four sounds (rain, ocean waves, a soft whoosh, " +
                "wind chimes), all made on the phone, original, with no downloads. " +
                "Each starts very quietly, has three loudness steps and an optional stop timer. " +
                "Nothing plays until your child taps a sound. You can switch sounds off in Sensory settings.",
            "🌊", C.MUSIC, K.SOFT_SOUND, onByDefault = true,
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
            "Lie between two big pillows and squish them down on you.",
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
            "rainbow_breathing", "Rainbow breathing",
            "Slide your finger along the rainbow. Breathe if you want to.",
            "Trace a rainbow shape with a finger, up one side and down the other. Breathing along is optional, and there is no holding.",
            "🌈", C.BREATHING,
        ),
        Seed(
            "star_breathing", "Star breathing",
            "Trace the points of a star with your finger. Rest a moment at each point if you like.",
            "Gives the eyes and a finger a simple path. Skip any breath holding; resting is optional.",
            "⭐", C.BREATHING,
        ),
        Seed(
            "flower_candle", "Smell the flower, blow the candle",
            "Pretend to smell a flower, then blow out a candle.",
            "Pretend play gives a slow breath with no counting. Practise on calm days first.",
            "🌸", C.BREATHING,
        ),
        Seed(
            "squeeze_let_go", "Squeeze and let go",
            "Squeeze your hands into fists, then let them go floppy.",
            "A gentle form of muscle relaxation: tense, then relax. Your child can repeat it as often as they like.",
            "✊", C.PRESSURE,
        ),
        Seed(
            "calming_sequence", "Calming squeezes",
            "Squeeze your hands together. Rub your arms. Rub your legs.",
            "Self-applied pressure steps a child can repeat. No grown-up touch needed.",
            "🙌", C.PRESSURE,
        ),
        Seed(
            "punch_pillow", "Punch a pillow",
            "Punch a big pillow as hard as you like.",
            "A safe outlet for angry energy. Use a big cushion on a soft surface with space around it.",
            "🥊", C.PRESSURE,
        ),
        Seed(
            "lotion_hands", "Lotion hands",
            "Rub lotion on your hands and press firmly.",
            "Self-applied firm touch. Let your child do it themselves; check for skin sensitivities.",
            "🧴", C.PRESSURE,
        ),
        Seed(
            "body_sock_tunnel", "Tunnel or body sock",
            "Crawl through your tunnel, or stretch in your body sock.",
            "Equipment some families own. Gives all-over pressure and a cosy, enclosed feeling. Head stays free in a body sock.",
            "🕳️", C.PRESSURE,
        ),
        Seed(
            "chair_pushups", "Chair push-ups",
            "Put your hands on your chair and push yourself up.",
            "Heavy work you can do sitting down, so it also works at school.",
            "💺", C.MOVEMENT,
        ),
        Seed(
            "backpack_walk", "Heavy backpack walk",
            "Carry your backpack around the room or garden.",
            "Carrying weight gives strong muscle input. Keep the load light enough to be safe for your child.",
            "🎒", C.MOVEMENT,
        ),
        Seed(
            "star_jumps", "Star jumps",
            "Do 10 big star jumps.",
            "A short burst of hard exercise can help with worried or wound-up feelings.",
            "🤸", C.MOVEMENT,
        ),
        Seed(
            "frog_bear", "Frog jumps and bear crawls",
            "Hop like a frog. Crawl like a bear.",
            "Adds to the animal walk. Make sure there is space and nothing to trip on.",
            "🐸", C.MOVEMENT,
        ),
        Seed(
            "dance", "Dance it out",
            "Put on a song and dance any way you like.",
            "Free movement to a favourite song. There is no wrong way to dance.",
            "💃", C.MOVEMENT,
        ),
        Seed(
            "go_walk", "Go for a walk",
            "Take a walk with a grown-up.",
            "Simple and works almost anywhere. Walking side by side can feel easier than talking face to face.",
            "🚶", C.MOVEMENT,
        ),
        Seed(
            "swing_spin", "Swing or spin",
            "Swing slowly, or spin a little.",
            "Movement through space. Some children seek it, others find it too much, so only turn this on if it suits your child.",
            "🛝", C.MOVEMENT,
        ),
        Seed(
            "straw_sip", "Sip through a straw",
            "Sip something thick, like yoghurt or a smoothie, through a straw.",
            "Sucking hard through a straw gives calming mouth input. Choose a safe, familiar drink.",
            "🥤", C.COMFORT,
        ),
        Seed(
            "chew", "Chew something",
            "Chew your chewy necklace or something crunchy.",
            "Chewing calms some children. Chew necklaces are made for this; supervise for choking risk.",
            "🦷", C.COMFORT,
        ),
        Seed(
            "special_interest", "My favourite thing",
            "Spend some time with your favourite thing.",
            "A special interest is a real calming tool, not a distraction to be limited during distress.",
            "🦕", C.COMFORT,
        ),
        Seed(
            "bath_time", "Warm bath",
            "Have a warm, bubbly bath.",
            "Calming for some children and stimulating for others. Supervise, and check the water temperature.",
            "🛁", C.COMFORT,
        ),
        Seed(
            "calm_colouring", "Calm colouring",
            "Colour a picture slowly.",
            "Colouring gives the hands and eyes one gentle job. Keep a few colouring sheets in the calm-down box.",
            "🖍️", C.VISUAL,
        ),
        Seed(
            "find_sort", "Find and sort",
            "Find something brown, something round and something soft.",
            "A noticing game that gives the mind a small job. Best when a little upset, not at the peak.",
            "🔎", C.VISUAL,
        ),
        Seed(
            "five_senses", "5 things I notice",
            "Find 5 things you see, 4 you can touch, 3 you hear, 2 you smell and 1 you taste. Skip any you like.",
            "A longer version of Look around, for older children when mildly upset. Any step can be skipped.",
            "🖐", C.VISUAL,
        ),
        Seed(
            "bubbles", "Blow bubbles",
            "Blow bubbles and watch them float.",
            "Real bubbles slow the breath without asking for it, and are fun to watch.",
            "🫧", C.VISUAL,
        ),
        Seed(
            "happy_place", "My happy place",
            "Close your eyes, or don't, and think of a place you love.",
            "Picturing a favourite place, like the beach or grandma's house, can be soothing. Eyes open is fine too.",
            "🏖️", C.QUIET,
        ),
        Seed(
            "count_turtles", "Count 10 turtles",
            "Count 10 turtles slowly. 1 turtle, 2 turtles…",
            "Counting gives the mind one simple job.",
            "🐢", C.QUIET,
        ),
        Seed(
            "read_book", "Look at a book",
            "Read or look at a favourite book.",
            "A familiar book is a quiet, predictable comfort.",
            "📚", C.QUIET,
        ),
        Seed(
            "draw", "Draw",
            "Draw whatever you like.",
            "Gives the hands a job. Scribbling hard is fine too.",
            "✏️", C.FIDGET,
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
