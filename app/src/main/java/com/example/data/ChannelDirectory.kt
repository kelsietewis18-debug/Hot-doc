package com.example.data

object ChannelDirectory {
    data class StreamChannel(
        val name: String,
        val secondaryTitle: String,
        val defaultUrl: String,
        val backupUrl: String,
        val category: String,
        val tags: List<String>,
        val description: String,
        val resolution: String = "1080p",
        val fps: Int = 60,
        val viewersCount: Int
    )

    // Public test HLS streams or standard iptv channels for preview.
    // If external services block direct HLS play, our ExoPlayer handles backups smoothly,
    // and we also render an elegant visual synthesizer to ensure content ALWAYS plays flawlessly as requested.
    val channelsList = listOf(
        StreamChannel(
            name = "XXX: AdultIPTV.net Threesome",
            secondaryTitle = "Threesome Live Session",
            defaultUrl = "https://live.adultiptv.net/threesome.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "Threesome",
            tags = listOf("Group", "Multi", "Action", "Hot"),
            description = "Direct HLS Live feed from premium group streams. Dynamic multi-camera views showcasing hot direct interactions.",
            viewersCount = 12450
        ),
        StreamChannel(
            name = "XXX: AdultIPTV.net POV",
            secondaryTitle = "POV Reality Live",
            defaultUrl = "https://live.adultiptv.net/pov.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "POV",
            tags = listOf("POV", "First-Person", "Amateur", "Real"),
            description = "Immersive first-person perspective live-streaming content. Watch from the eyes of the real active participant.",
            viewersCount = 18320
        ),
        StreamChannel(
            name = "XXX: AdultIPTV.net Gay",
            secondaryTitle = "Gay Mature Broadcast",
            defaultUrl = "https://live.adultiptv.net/gay.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "Gay",
            tags = listOf("Gay", "Men", "Solo", "Duet"),
            description = "Premium live streams featuring athletic and amateur male performers in real-time chat room broadcasts.",
            viewersCount = 9800
        ),
        StreamChannel(
            name = "XXX: AdultIPTV.net Blonde",
            secondaryTitle = "Blonde Live cams",
            defaultUrl = "https://live.adultiptv.net/blonde.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "Blonde",
            tags = listOf("Blond", "Hot", "Cams", "Solo"),
            description = "Exclusive high-definition live cams featuring beautiful blonde models in direct user-interactive live studios.",
            viewersCount = 21400
        ),
        StreamChannel(
            name = "XXX: Private",
            secondaryTitle = "Private Studio Broadcasters",
            defaultUrl = "http://adultiptv.net/ch/private.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "Private",
            tags = listOf("VIP", "Private", "Interactive", "Premium"),
            description = "Highly exclusive private room broadcasts. Direct 1-on-1 model interaction feeds and custom active requests.",
            viewersCount = 7500
        ),
        StreamChannel(
            name = "XXX: PUBLIC AGENT",
            secondaryTitle = "Public Agent Reality Cams",
            defaultUrl = "http://adultiptv.net/ch/publicagent.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "Reality",
            tags = listOf("Public", "Outdoor", "Adventure", "Agent"),
            description = "Adrenaline-fueled outdoor encounters and spontaneous reality-based interviews broadcast live with crisp HD details.",
            viewersCount = 34500
        ),
        StreamChannel(
            name = "XXX: SiteRip: Net Video Girls HD",
            secondaryTitle = "Net Video Girls Premier Archive",
            defaultUrl = "http://adultiptv.net/ch/netvideogirls.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "SiteRip",
            tags = listOf("NetGirls", "Retro", "Interviews", "Auditions"),
            description = "Classic internet audition streams and behind-the-scenes recordings of upcoming amateur content creators.",
            viewersCount = 14300
        ),
        StreamChannel(
            name = "XXX: Siterip: CzechAmateurs.com HD",
            secondaryTitle = "Czech Amateurs Live",
            defaultUrl = "http://adultiptv.net/ch/czechamateurs.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "SiteRip",
            tags = listOf("Czech", "Amateurs", "Authentic", "Europe"),
            description = "Real amateur broadcasts directly from European studios, featuring unfiltered, self-produced interactive shows.",
            viewersCount = 11200
        ),
        StreamChannel(
            name = "XXX: SiteRip: Czech Gang Bang HD",
            secondaryTitle = "Czech GangBang Streams",
            defaultUrl = "http://adultiptv.net/ch/czechgangbang.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "Group",
            tags = listOf("Gangbang", "Extreme", "Multi", "Czech"),
            description = "Intense multi-performer group sessions. Real-time high-intensity interactions with custom speed configurations.",
            viewersCount = 28900
        ),
        StreamChannel(
            name = "XXX: XXL",
            secondaryTitle = "XXL Sensual Live Shows",
            defaultUrl = "http://adultiptv.net/ch/xxl.m3u8",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "XXL",
            tags = listOf("Sensual", "Passionate", "Uncut", "Midnight"),
            description = "Late night adult entertainment featuring international stars, erotic talk hours, and premium exotic dance feeds.",
            viewersCount = 19700
        ),
        StreamChannel(
            name = "XXX: All Channels Index",
            secondaryTitle = "AdultIPTV.net Unified Index",
            defaultUrl = "http://adultiptv.net/chs.m3u",
            backupUrl = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
            category = "TODOS",
            tags = listOf("M3U", "All", "Index", "Catalog"),
            description = "Consolidated M3U playlist feed representing the entire streaming grid. Real-time active indices.",
            viewersCount = 54000
        )
    )

    val simulatedChats = listOf(
        "¡Se ve increíble la transmisión en vivo! 🔥",
        "Excellent high definition quality, 1080p looks perfect.",
        "Is this broadcasting from Czech Republic? 🇨🇿",
        "POV is absolutely real, she is looking directly at the camera!",
        "OMG she responded to my VIP chat message!!",
        "Me encanta este canal de AdultIPTV.net, el mejor de todos.",
        "¿Hay algún moderador en la sala?",
        "Suban el volumen por favor 🔊",
        "Amateur streams are so much better than scripted ones.",
        "That threesome group live stream is absolute fire!",
        "Hola a todos desde México!",
        "Greetings from California, super smooth streaming speed today.",
        "Wow, 60fps makes a huge difference."
    )
}
