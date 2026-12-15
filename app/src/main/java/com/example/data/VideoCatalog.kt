package com.example.data

object VideoCatalog {
    // Verified active, public HTTPS MP4 streams (Google Media3 test buckets, W3C, W3Schools, Test-Videos)
    private const val STREAM_BIG_BUCK = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4"
    private const val STREAM_ELEPHANTS = "https://media.w3.org/2010/05/sintel/trailer.mp4"
    private const val STREAM_BLAZES = "https://storage.googleapis.com/exoplayer-test-media-1/mp4/dizzy-with-tx3g.mp4"
    private const val STREAM_ESCAPES = "https://storage.googleapis.com/exoplayer-test-media-1/mp4/android-screens-10s.mp4"
    private const val STREAM_FUN = "https://www.w3schools.com/html/mov_bbb.mp4"
    private const val STREAM_JOYRIDES = "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/720/Big_Buck_Bunny_720_10s_1MB.mp4"
    private const val STREAM_MELTDOWNS = "https://test-videos.co.uk/vids/sintel/mp4/h264/360/Sintel_360_10s_1MB.mp4"
    private const val STREAM_SINTEL = "https://media.w3.org/2010/05/sintel/trailer.mp4"
    private const val STREAM_SUBARU = "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/360/Big_Buck_Bunny_360_10s_1MB.mp4"
    private const val STREAM_TEARS = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4"
    private const val STREAM_BULLRUN = "https://storage.googleapis.com/exoplayer-test-media-1/mp4/dizzy-with-tx3g.mp4"
    private const val STREAM_GRAND = "https://www.w3schools.com/html/mov_bbb.mp4"

    val FALLBACK_STREAM_URLS: List<String> = listOf(
        "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4",
        "https://storage.googleapis.com/exoplayer-test-media-1/mp4/dizzy-with-tx3g.mp4",
        "https://www.w3schools.com/html/mov_bbb.mp4",
        "https://media.w3.org/2010/05/sintel/trailer.mp4"
    )

    val categories: List<String> = listOf(
        "All",
        "Music",
        "Bhojpuri",
        "Bollywood",
        "Gaming",
        "Tech",
        "Live",
        "Comedy",
        "Movies",
        "Sports",
        "News",
        "Education",
        "Podcasts",
        "Travel",
        "Cooking",
        "Fitness",
        "Cars",
        "Nature 4K"
    )

    val channels: List<ChannelInfo> = listOf(
        ChannelInfo(
            id = "ch_desi_records",
            name = "Desi Records Bhojpuri",
            handle = "@DesiRecordsBhojpuri",
            avatarUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=200&q=80",
            subscriberText = "8.4M subscribers",
            bannerColorHex = 0xFFC62828,
            bio = "Official Bhojpuri & Desi music label bringing trending hits, folk fusion, and 4K music videos."
        ),
        ChannelInfo(
            id = "ch_melody_beats",
            name = "Melody Studio India",
            handle = "@MelodyStudioIN",
            avatarUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=200&q=80",
            subscriberText = "14.2M subscribers",
            bannerColorHex = 0xFFAD1457,
            bio = "Bollywood unplugged sessions, romantic hits, and lossless background audio mixes."
        ),
        ChannelInfo(
            id = "ch_tech_pulse",
            name = "TechPulse Hindi",
            handle = "@TechPulseHindi",
            avatarUrl = "https://images.unsplash.com/photo-1518770660439-4636190af475?w=200&q=80",
            subscriberText = "5.1M subscribers",
            bannerColorHex = 0xFF1565C0,
            bio = "Honest smartphone reviews, Android tips, 4K camera tests, and daily gadget news."
        ),
        ChannelInfo(
            id = "ch_arena_gaming",
            name = "Nitro Arena Gaming",
            handle = "@NitroArenaLive",
            avatarUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=200&q=80",
            subscriberText = "6.8M subscribers",
            bannerColorHex = 0xFF4527A0,
            bio = "Live esports tournaments, BGMI & GTA highlights, and 60fps pro gameplay."
        ),
        ChannelInfo(
            id = "ch_cine_world",
            name = "CineWorld 4K Studios",
            handle = "@CineWorld4K",
            avatarUrl = "https://images.unsplash.com/photo-1485846234645-a62644f84728?w=200&q=80",
            subscriberText = "11.9M subscribers",
            bannerColorHex = 0xFF283593,
            bio = "Award-winning open cinema short films, sci-fi 4K trailers, and visual effects breakdowns."
        ),
        ChannelInfo(
            id = "ch_auto_drive",
            name = "TurboDrive Garage",
            handle = "@TurboDriveGarage",
            avatarUrl = "https://images.unsplash.com/photo-1492144534655-ae79c964c9d7?w=200&q=80",
            subscriberText = "3.7M subscribers",
            bannerColorHex = 0xFFBF360C,
            bio = "Supercars, off-road rally tests, budget car challenges, and exhaust sound checks."
        ),
        ChannelInfo(
            id = "ch_earth_uhd",
            name = "Earth 4K Ultra",
            handle = "@Earth4KUltra",
            avatarUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=200&q=80",
            subscriberText = "9.3M subscribers",
            bannerColorHex = 0xFF2E7D32,
            bio = "Breathtaking 4K HDR landscapes, mountain drones, wildlife, and sleep relaxation sounds."
        ),
        ChannelInfo(
            id = "ch_code_craft",
            name = "CodeCraft Academy",
            handle = "@CodeCraftAcademy",
            avatarUrl = "https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=200&q=80",
            subscriberText = "2.9M subscribers",
            bannerColorHex = 0xFF00695C,
            bio = "Kotlin, Android Jetpack Compose, Python, and AI engineering full masterclasses."
        ),
        ChannelInfo(
            id = "ch_chef_spice",
            name = "Royal Spice Kitchen",
            handle = "@RoyalSpiceKitchen",
            avatarUrl = "https://images.unsplash.com/photo-1556910103-1c02745aae4d?w=200&q=80",
            subscriberText = "4.6M subscribers",
            bannerColorHex = 0xFFE65100,
            bio = "Street food secrets, dhaba style curries, and 10-minute home recipes."
        ),
        ChannelInfo(
            id = "ch_sports_buzz",
            name = "Cricket & Sports Central",
            handle = "@SportsCentralLive",
            avatarUrl = "https://images.unsplash.com/photo-1531415074968-036ba1b575da?w=200&q=80",
            subscriberText = "12.5M subscribers",
            bannerColorHex = 0xFF0277BD,
            bio = "Match highlights, live score commentary, cricket analysis, and football moments."
        ),
        ChannelInfo(
            id = "ch_comedy_hub",
            name = "Desi Laughs Club",
            handle = "@DesiLaughsClub",
            avatarUrl = "https://images.unsplash.com/photo-1527224857830-43a7acc85260?w=200&q=80",
            subscriberText = "7.4M subscribers",
            bannerColorHex = 0xFFF57F17,
            bio = "Stand-up comedy specials, relatable family sketches, and daily laugh riots."
        ),
        ChannelInfo(
            id = "ch_news_now",
            name = "Bharat News 24x7",
            handle = "@BharatNews24x7",
            avatarUrl = "https://images.unsplash.com/photo-1504711434969-e33886168f5c?w=200&q=80",
            subscriberText = "16.1M subscribers",
            bannerColorHex = 0xFFB71C1C,
            bio = "Breaking national & world headlines, tech policy, and live daily bulletins."
        )
    )

    val videos: List<VideoItem> = listOf(
        VideoItem(
            id = "vid_bhojpuri_hit_1",
            title = "#Video - सुता रजऊ - #SamarSingh - Suta Rajau - Ft. Anjali Yadav - New Bhojpuri Hit Song 4K",
            description = "Official 4K music video from Desi Records Bhojpuri. Stream ad-free with background music enabled and 4K offline download support!",
            channelId = "ch_desi_records",
            channelName = "Desi Records Bhojpuri",
            channelHandle = "@DesiRecordsBhojpuri",
            channelAvatarUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=200&q=80",
            subscriberCountText = "8.4M",
            thumbnailUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=960&q=80",
            streamUrl = STREAM_FUN,
            durationText = "3:05",
            durationMs = 185_000L,
            viewsText = "742K views",
            publishedAgo = "10d ago",
            category = "Bhojpuri",
            likesCount = 68400L,
            isMusic = true,
            isHyped = true,
            captionBadge = "[संगीत]",
            sampleCaptions = listOf(
                "[संगीत] ♪ ढोल और धमाकेदार बीट्स शुरू होते हैं ♪",
                "♪ सुता रजऊ - सुपरहिट भोजपुरी धमाका 4K ♪",
                "[संगीत] ♪ बैकग्राउंड म्यूजिक के साथ आनंद लें ♪"
            ),
            sampleComments = listOf(
                SampleComment("c1", "Rahul Yadav", "2 days ago", "Kya zabardast gaana hai! Background me screen off karke bhi sun rha hu 🔥", 1420),
                SampleComment("c2", "Priya Singh", "5 days ago", "4K quality me download kar liya, bina kisi ad ke maza aa gaya ❤️", 834)
            )
        ),
        VideoItem(
            id = "vid_bollywood_lofi",
            title = "Arijit & Lo-Fi Midnight Acoustic Jukebox | Non-Stop Chill Beats for Sleep & Study (1 Hour)",
            description = "Relaxing late night Indian acoustic & lo-fi beats. Turn off your screen and enjoy seamless background audio playback.",
            channelId = "ch_melody_beats",
            channelName = "Melody Studio India",
            channelHandle = "@MelodyStudioIN",
            channelAvatarUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=200&q=80",
            subscriberCountText = "14.2M",
            thumbnailUrl = "https://images.unsplash.com/photo-1511379938547-c1f69419868d?w=960&q=80",
            streamUrl = STREAM_ESCAPES,
            durationText = "58:14",
            durationMs = 3_494_000L,
            viewsText = "4.8M views",
            publishedAgo = "3 weeks ago",
            category = "Music",
            likesCount = 294000L,
            isMusic = true,
            isHyped = true,
            captionBadge = "[Music]",
            sampleCaptions = listOf(
                "♪ Soft rain and acoustic guitar chords ♪",
                "♪ Midnight Lo-Fi India — Ad-Free Stream ♪"
            ),
            sampleComments = listOf(
                SampleComment("c3", "Aman Verma", "1 week ago", "Best playlist for coding late at night with background audio!", 2150)
            )
        ),
        VideoItem(
            id = "vid_scifi_tears_4k",
            title = "Tears of Steel — Full Sci-Fi Movie in 4K Ultra HD | Futuristic Action & VFX Masterpiece",
            description = "A group of warriors and scientists gather in Amsterdam to stage a crucial event from the past in a desperate attempt to save the world from destructive robots.",
            channelId = "ch_cine_world",
            channelName = "CineWorld 4K Studios",
            channelHandle = "@CineWorld4K",
            channelAvatarUrl = "https://images.unsplash.com/photo-1485846234645-a62644f84728?w=200&q=80",
            subscriberCountText = "11.9M",
            thumbnailUrl = "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=960&q=80",
            streamUrl = STREAM_TEARS,
            durationText = "12:14",
            durationMs = 734_000L,
            viewsText = "9.2M views",
            publishedAgo = "1 month ago",
            category = "Movies",
            likesCount = 512000L,
            is4KAvailable = true,
            captionBadge = "[CC]",
            sampleCaptions = listOf(
                "Thom: You're a good friend, Celia.",
                "System alert: Mech perimeter breached in Sector 4.",
                "Initiating quantum memory synchronization..."
            ),
            sampleComments = listOf(
                SampleComment("c4", "Vikram Joshi", "3 days ago", "Watching this in 4K with Picture-in-Picture mode is so smooth!", 910)
            )
        ),
        VideoItem(
            id = "vid_tech_flagship",
            title = "2026 Flagship Smartphone Camera Shootout! 4K 120fps Night Test & Battery Drain Battle",
            description = "Complete blind camera comparison, gaming thermals, display brightness test, and fast charging breakdown in Hindi & English.",
            channelId = "ch_tech_pulse",
            channelName = "TechPulse Hindi",
            channelHandle = "@TechPulseHindi",
            channelAvatarUrl = "https://images.unsplash.com/photo-1518770660439-4636190af475?w=200&q=80",
            subscriberCountText = "5.1M",
            thumbnailUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=960&q=80",
            streamUrl = STREAM_BLAZES,
            durationText = "16:42",
            durationMs = 1_002_000L,
            viewsText = "1.3M views",
            publishedAgo = "2 days ago",
            category = "Tech",
            likesCount = 92400L,
            isHyped = true,
            captionBadge = "[CC]",
            sampleCaptions = listOf(
                "Welcome back to TechPulse! Today we test 2026 flagship cameras.",
                "Notice the low-light dynamic range at 4K 120fps."
            )
        ),
        VideoItem(
            id = "vid_gaming_esports",
            title = "LIVE: Grand Championship Finals 2026 | Pro Squad Clutches & 1v4 Highlights 60FPS",
            description = "Watch the live esports grand finals ad-free with ultra-low latency and high bitrate playback.",
            channelId = "ch_arena_gaming",
            channelName = "Nitro Arena Gaming",
            channelHandle = "@NitroArenaLive",
            channelAvatarUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=200&q=80",
            subscriberCountText = "6.8M",
            thumbnailUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=960&q=80",
            streamUrl = STREAM_JOYRIDES,
            durationText = "LIVE",
            durationMs = 600_000L,
            viewsText = "84K watching",
            publishedAgo = "Streaming now",
            category = "Live",
            likesCount = 128000L,
            isLive = true
        ),
        VideoItem(
            id = "vid_nature_4k_bunny",
            title = "Big Buck Bunny 4K Remastered | Enchanted Forest Animation & Nature Soundscape",
            description = "Iconic high-frame-rate animated featurette remastered for crisp HDR displays. Try 2x to 8x turbo playback or download offline!",
            channelId = "ch_earth_uhd",
            channelName = "Earth 4K Ultra",
            channelHandle = "@Earth4KUltra",
            channelAvatarUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=200&q=80",
            subscriberCountText = "9.3M",
            thumbnailUrl = "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?w=960&q=80",
            streamUrl = STREAM_BIG_BUCK,
            durationText = "9:56",
            durationMs = 596_000L,
            viewsText = "18.6M views",
            publishedAgo = "2 months ago",
            category = "Nature 4K",
            likesCount = 875000L,
            is4KAvailable = true,
            captionBadge = "[4K HDR]"
        ),
        VideoItem(
            id = "vid_cars_rally",
            title = "Subaru Rally Street & Dirt Drift Test | Pure Boxer Engine Exhaust Sound (No Music)",
            description = "Raw turbocharged rally action on asphalt and gravel tracks. Put on headphones for pure mechanical sound.",
            channelId = "ch_auto_drive",
            channelName = "TurboDrive Garage",
            channelHandle = "@TurboDriveGarage",
            channelAvatarUrl = "https://images.unsplash.com/photo-1492144534655-ae79c964c9d7?w=200&q=80",
            subscriberCountText = "3.7M",
            thumbnailUrl = "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=960&q=80",
            streamUrl = STREAM_SUBARU,
            durationText = "9:54",
            durationMs = 594_000L,
            viewsText = "2.1M views",
            publishedAgo = "5 days ago",
            category = "Cars",
            likesCount = 114000L
        ),
        VideoItem(
            id = "vid_sintel_fantasy",
            title = "Sintel — Epic Dragon Fantasy Short Film | Full 4K Cinematic Experience",
            description = "A lonely young woman named Sintel searches the world for her lost baby dragon Scales in this emotional fantasy adventure.",
            channelId = "ch_cine_world",
            channelName = "CineWorld 4K Studios",
            channelHandle = "@CineWorld4K",
            channelAvatarUrl = "https://images.unsplash.com/photo-1485846234645-a62644f84728?w=200&q=80",
            subscriberCountText = "11.9M",
            thumbnailUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?w=960&q=80",
            streamUrl = STREAM_SINTEL,
            durationText = "14:48",
            durationMs = 888_000L,
            viewsText = "15.4M views",
            publishedAgo = "6 months ago",
            category = "Movies",
            likesCount = 730000L,
            captionBadge = "[CC]"
        ),
        VideoItem(
            id = "vid_coding_android",
            title = "Complete Android & Kotlin Jetpack Compose Course 2026 | Build Real Apps from Zero to Pro",
            description = "Learn Material 3, Coroutines, ExoPlayer, Firebase, and Clean Architecture. Speed up lectures up to 4x-8x using Turbo Playback!",
            channelId = "ch_code_craft",
            channelName = "CodeCraft Academy",
            channelHandle = "@CodeCraftAcademy",
            channelAvatarUrl = "https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=200&q=80",
            subscriberCountText = "2.9M",
            thumbnailUrl = "https://images.unsplash.com/photo-1461749280684-dccba630e2f6?w=960&q=80",
            streamUrl = STREAM_ELEPHANTS,
            durationText = "10:53",
            durationMs = 653_000L,
            viewsText = "890K views",
            publishedAgo = "1 week ago",
            category = "Education",
            likesCount = 61200L,
            captionBadge = "[CC]"
        ),
        VideoItem(
            id = "vid_cooking_biryani",
            title = "Hyderabadi Dum Biryani Street Style Secret Recipe | Step-by-Step Aromatic Masala Guide",
            description = "Authentic charcoal dum biryani cooked to perfection with long-grain basmati rice and saffron milk.",
            channelId = "ch_chef_spice",
            channelName = "Royal Spice Kitchen",
            channelHandle = "@RoyalSpiceKitchen",
            channelAvatarUrl = "https://images.unsplash.com/photo-1556910103-1c02745aae4d?w=200&q=80",
            subscriberCountText = "4.6M",
            thumbnailUrl = "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=960&q=80",
            streamUrl = STREAM_MELTDOWNS,
            durationText = "11:20",
            durationMs = 680_000L,
            viewsText = "3.4M views",
            publishedAgo = "2 weeks ago",
            category = "Cooking",
            likesCount = 198000L
        ),
        VideoItem(
            id = "vid_cricket_thriller",
            title = "Last Over Thriller! 24 Needed Off 6 Balls | Unbelievable Cricket Finish Highlights",
            description = "Relive the most electrifying final over chase under floodlights with roaring stadium atmosphere.",
            channelId = "ch_sports_buzz",
            channelName = "Cricket & Sports Central",
            channelHandle = "@SportsCentralLive",
            channelAvatarUrl = "https://images.unsplash.com/photo-1531415074968-036ba1b575da?w=200&q=80",
            subscriberCountText = "12.5M",
            thumbnailUrl = "https://images.unsplash.com/photo-1531415074968-036ba1b575da?w=960&q=80",
            streamUrl = STREAM_BULLRUN,
            durationText = "8:15",
            durationMs = 495_000L,
            viewsText = "6.7M views",
            publishedAgo = "4 days ago",
            category = "Sports",
            likesCount = 410000L,
            isHyped = true
        ),
        VideoItem(
            id = "vid_comedy_standup",
            title = "Indian Parents & Mobile Phones — Stand-Up Comedy Full Special | Non-Stop Laughter",
            description = "Hilarious relatable comedy about family WhatsApp groups, Wi-Fi passwords, and hostel life.",
            channelId = "ch_comedy_hub",
            channelName = "Desi Laughs Club",
            channelHandle = "@DesiLaughsClub",
            channelAvatarUrl = "https://images.unsplash.com/photo-1527224857830-43a7acc85260?w=200&q=80",
            subscriberCountText = "7.4M",
            thumbnailUrl = "https://images.unsplash.com/photo-1527224857830-43a7acc85260?w=960&q=80",
            streamUrl = STREAM_GRAND,
            durationText = "9:27",
            durationMs = 567_000L,
            viewsText = "5.3M views",
            publishedAgo = "6 days ago",
            category = "Comedy",
            likesCount = 342000L
        ),
        VideoItem(
            id = "vid_news_evening",
            title = "Evening Prime Bulletin: India Tech Boom, Space Mission Milestone & Weather Update",
            description = "Fast, crisp 10-minute evening news roundup covering top national, business, and science headlines.",
            channelId = "ch_news_now",
            channelName = "Bharat News 24x7",
            channelHandle = "@BharatNews24x7",
            channelAvatarUrl = "https://images.unsplash.com/photo-1504711434969-e33886168f5c?w=200&q=80",
            subscriberCountText = "16.1M",
            thumbnailUrl = "https://images.unsplash.com/photo-1495020689067-958852a7765e?w=960&q=80",
            streamUrl = STREAM_BLAZES,
            durationText = "10:05",
            durationMs = 605_000L,
            viewsText = "620K views",
            publishedAgo = "3 hours ago",
            category = "News",
            likesCount = 29400L,
            isLive = true
        ),
        VideoItem(
            id = "vid_travel_ladakh",
            title = "Solo Bike Ride to Ladakh & Pangong Lake 4K | Himalayan Road Trip Cinematic Vlog",
            description = "Crossing Khardung La at 17,982 ft with stunning drone shots and campfire stories.",
            channelId = "ch_earth_uhd",
            channelName = "Earth 4K Ultra",
            channelHandle = "@Earth4KUltra",
            channelAvatarUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=200&q=80",
            subscriberCountText = "9.3M",
            thumbnailUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=960&q=80",
            streamUrl = STREAM_ESCAPES,
            durationText = "18:30",
            durationMs = 1_110_000L,
            viewsText = "2.9M views",
            publishedAgo = "12 days ago",
            category = "Travel",
            likesCount = 175000L
        ),
        VideoItem(
            id = "vid_bollywood_party",
            title = "Bollywood Dance Party Megamix 2026 | Bass Boosted DJ Club Mashup (Audio + 4K Visuals)",
            description = "Non-stop Bollywood party anthems mastered for car audio and Bluetooth speakers.",
            channelId = "ch_melody_beats",
            channelName = "Melody Studio India",
            channelHandle = "@MelodyStudioIN",
            channelAvatarUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=200&q=80",
            subscriberCountText = "14.2M",
            thumbnailUrl = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=960&q=80",
            streamUrl = STREAM_FUN,
            durationText = "24:10",
            durationMs = 1_450_000L,
            viewsText = "7.9M views",
            publishedAgo = "3 weeks ago",
            category = "Bollywood",
            likesCount = 460000L,
            isMusic = true,
            captionBadge = "[संगीत]"
        ),
        VideoItem(
            id = "vid_podcast_creators",
            title = "How Top Indian Creators Built Million-Subscriber Channels | Deep Dive Podcast #42",
            description = "Unfiltered conversation about storytelling, cameras, burnout, and audience growth. Listen with screen off!",
            channelId = "ch_tech_pulse",
            channelName = "TechPulse Hindi",
            channelHandle = "@TechPulseHindi",
            channelAvatarUrl = "https://images.unsplash.com/photo-1518770660439-4636190af475?w=200&q=80",
            subscriberCountText = "5.1M",
            thumbnailUrl = "https://images.unsplash.com/photo-1590602847861-f357a9332bbc?w=960&q=80",
            streamUrl = STREAM_TEARS,
            durationText = "42:18",
            durationMs = 2_538_000L,
            viewsText = "510K views",
            publishedAgo = "1 week ago",
            category = "Podcasts",
            likesCount = 38900L
        ),
        VideoItem(
            id = "vid_fitness_hiit",
            title = "15-Minute Full Body Home Workout (No Equipment) | Fat Burn & Core Strength Routine",
            description = "Follow along daily with clear form cues and high-energy workout music.",
            channelId = "ch_sports_buzz",
            channelName = "Cricket & Sports Central",
            channelHandle = "@SportsCentralLive",
            channelAvatarUrl = "https://images.unsplash.com/photo-1531415074968-036ba1b575da?w=200&q=80",
            subscriberCountText = "12.5M",
            thumbnailUrl = "https://images.unsplash.com/photo-1517836357463-d25dfeac3438?w=960&q=80",
            streamUrl = STREAM_JOYRIDES,
            durationText = "15:00",
            durationMs = 900_000L,
            viewsText = "1.8M views",
            publishedAgo = "9 days ago",
            category = "Fitness",
            likesCount = 95000L
        ),
        VideoItem(
            id = "vid_gaming_gta",
            title = "Next-Gen Open World 4K Ray Tracing Gameplay | Ultra Realistic Rain & Night City Drive",
            description = "Maxed-out PC graphics test at native 4K 60fps with full path tracing enabled.",
            channelId = "ch_arena_gaming",
            channelName = "Nitro Arena Gaming",
            channelHandle = "@NitroArenaLive",
            channelAvatarUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=200&q=80",
            subscriberCountText = "6.8M",
            thumbnailUrl = "https://images.unsplash.com/photo-1538481199705-c710c4e965fc?w=960&q=80",
            streamUrl = STREAM_BULLRUN,
            durationText = "13:22",
            durationMs = 802_000L,
            viewsText = "3.1M views",
            publishedAgo = "5 days ago",
            category = "Gaming",
            likesCount = 218000L
        )
    )

    val shorts: List<VideoItem> = listOf(
        VideoItem(
            id = "short_1",
            title = "Bhojpuri Hook Step Viral Dance Challenge 🔥 #shorts #music",
            description = "Trending dance reel in crystal clear HD!",
            channelId = "ch_desi_records",
            channelName = "Desi Records Bhojpuri",
            channelHandle = "@DesiRecordsBhojpuri",
            channelAvatarUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=200&q=80",
            subscriberCountText = "8.4M",
            thumbnailUrl = "https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=720&q=80",
            streamUrl = STREAM_FUN,
            durationText = "0:45",
            durationMs = 45_000L,
            viewsText = "3.2M views",
            publishedAgo = "1d ago",
            category = "Music",
            likesCount = 245000L,
            isShort = true,
            isMusic = true
        ),
        VideoItem(
            id = "short_2",
            title = "Insane Supercar Exhaust Pop in Tunnel! 🏎️💨 #shorts #cars",
            description = "Turn your volume up for this pure engine note.",
            channelId = "ch_auto_drive",
            channelName = "TurboDrive Garage",
            channelHandle = "@TurboDriveGarage",
            channelAvatarUrl = "https://images.unsplash.com/photo-1492144534655-ae79c964c9d7?w=200&q=80",
            subscriberCountText = "3.7M",
            thumbnailUrl = "https://images.unsplash.com/photo-1544636331-e26879cd4d9b?w=720&q=80",
            streamUrl = STREAM_JOYRIDES,
            durationText = "0:32",
            durationMs = 32_000L,
            viewsText = "5.8M views",
            publishedAgo = "2d ago",
            category = "Cars",
            likesCount = 412000L,
            isShort = true
        ),
        VideoItem(
            id = "short_3",
            title = "Hidden Android Trick You Didn't Know! 📱⚡ #tech #shorts",
            description = "Boost your phone speed and battery in 15 seconds.",
            channelId = "ch_tech_pulse",
            channelName = "TechPulse Hindi",
            channelHandle = "@TechPulseHindi",
            channelAvatarUrl = "https://images.unsplash.com/photo-1518770660439-4636190af475?w=200&q=80",
            subscriberCountText = "5.1M",
            thumbnailUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=720&q=80",
            streamUrl = STREAM_BLAZES,
            durationText = "0:28",
            durationMs = 28_000L,
            viewsText = "1.9M views",
            publishedAgo = "6h ago",
            category = "Tech",
            likesCount = 156000L,
            isShort = true
        ),
        VideoItem(
            id = "short_4",
            title = "30-Second Street Chaat Makeover 😋🔥 #food #shorts",
            description = "Crispy, spicy, and tangy Indian street food perfection.",
            channelId = "ch_chef_spice",
            channelName = "Royal Spice Kitchen",
            channelHandle = "@RoyalSpiceKitchen",
            channelAvatarUrl = "https://images.unsplash.com/photo-1556910103-1c02745aae4d?w=200&q=80",
            subscriberCountText = "4.6M",
            thumbnailUrl = "https://images.unsplash.com/photo-1601050690597-df0568f70950?w=720&q=80",
            streamUrl = STREAM_MELTDOWNS,
            durationText = "0:36",
            durationMs = 36_000L,
            viewsText = "4.1M views",
            publishedAgo = "1d ago",
            category = "Cooking",
            likesCount = 319000L,
            isShort = true
        ),
        VideoItem(
            id = "short_5",
            title = "Himalayan Sunrise Above the Clouds 🏔️✨ #nature #4k",
            description = "Shot at 4K 60fps from 14,000 feet elevation.",
            channelId = "ch_earth_uhd",
            channelName = "Earth 4K Ultra",
            channelHandle = "@Earth4KUltra",
            channelAvatarUrl = "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=200&q=80",
            subscriberCountText = "9.3M",
            thumbnailUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=720&q=80",
            streamUrl = STREAM_ESCAPES,
            durationText = "0:24",
            durationMs = 24_000L,
            viewsText = "6.4M views",
            publishedAgo = "3d ago",
            category = "Nature 4K",
            likesCount = 528000L,
            isShort = true
        )
    )

    val notifications: List<NotificationItem> = listOf(
        NotificationItem(
            id = "n1",
            channelName = "Desi Records Bhojpuri",
            channelAvatarUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=200&q=80",
            title = "Desi Records Bhojpuri uploaded: #Video - सुता रजऊ - New 4K Hit Song",
            timeAgo = "2 hours ago",
            thumbnailUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=320&q=80",
            videoId = "vid_bhojpuri_hit_1",
            unread = true
        ),
        NotificationItem(
            id = "n2",
            channelName = "TechPulse Hindi",
            channelAvatarUrl = "https://images.unsplash.com/photo-1518770660439-4636190af475?w=200&q=80",
            title = "TechPulse Hindi uploaded: 2026 Flagship Smartphone Camera Shootout!",
            timeAgo = "5 hours ago",
            thumbnailUrl = "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=320&q=80",
            videoId = "vid_tech_flagship",
            unread = true
        ),
        NotificationItem(
            id = "n3",
            channelName = "Nitro Arena Gaming",
            channelAvatarUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=200&q=80",
            title = "Nitro Arena Gaming is LIVE: Grand Championship Finals 2026",
            timeAgo = "1 day ago",
            thumbnailUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=320&q=80",
            videoId = "vid_gaming_esports",
            unread = true
        ),
        NotificationItem(
            id = "n4",
            channelName = "Cricket & Sports Central",
            channelAvatarUrl = "https://images.unsplash.com/photo-1531415074968-036ba1b575da?w=200&q=80",
            title = "Last Over Thriller! 24 Needed Off 6 Balls Highlights",
            timeAgo = "2 days ago",
            thumbnailUrl = "https://images.unsplash.com/photo-1531415074968-036ba1b575da?w=320&q=80",
            videoId = "vid_cricket_thriller",
            unread = false
        ),
        NotificationItem(
            id = "n5",
            channelName = "Melody Studio India",
            channelAvatarUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=200&q=80",
            title = "Arijit & Lo-Fi Midnight Acoustic Jukebox is trending #1",
            timeAgo = "3 days ago",
            thumbnailUrl = "https://images.unsplash.com/photo-1511379938547-c1f69419868d?w=320&q=80",
            videoId = "vid_bollywood_lofi",
            unread = false
        )
    )

    val allItems: List<VideoItem> get() = videos + shorts

    fun findById(id: String): VideoItem? = allItems.firstOrNull { it.id == id }

    fun findChannelById(channelId: String): ChannelInfo? = channels.firstOrNull { it.id == channelId }
}
