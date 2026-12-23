package com.example.data.sports

enum class SportCategory(val id: String, val label: String) {
    ALL("all", "All Sports"),
    FOLLOWING("following", "Following"),
    COLLEGE("college", "College Sports"),
    FOOTBALL("football", "Football"),
    BASKETBALL("basketball", "Basketball"),
    BASEBALL_SOFTBALL("baseball", "Baseball & Softball"),
    SOCCER_PRO("soccer_pro", "Soccer & MLS"),
    SOCCER_COLLEGE("soccer_college", "College Soccer"),
    WORLD_CUP_USA("world_cup_usa", "World Cup & USA"),
    VOLLEYBALL("volleyball", "College Volleyball"),
    OTHER("other", "More Sports")
}

data class LeagueDefinition(
    val id: String,
    val name: String,
    val shortName: String,
    val category: SportCategory,
    val espnSport: String,
    val espnLeague: String,
    val fallbackBroadcastHints: List<String> = emptyList(),
    val filterUsaOnly: Boolean = false,
    val isFeaturedDefault: Boolean = false,
    val isCollege: Boolean = false,
    val defaultScoreboardGroup: String? = null
) {
    val slug: String get() = "$espnSport/$espnLeague"
}

object SportsCatalog {
    val leagues: List<LeagueDefinition> = listOf(
        // Football
        LeagueDefinition(
            id = "nfl",
            name = "NFL",
            shortName = "NFL",
            category = SportCategory.FOOTBALL,
            espnSport = "football",
            espnLeague = "nfl",
            fallbackBroadcastHints = listOf("CBS", "FOX", "NBC", "ESPN", "NFL Network", "ABC"),
            isFeaturedDefault = true
        ),
        LeagueDefinition(
            id = "cfb",
            name = "College Football",
            shortName = "CFB",
            category = SportCategory.FOOTBALL,
            espnSport = "football",
            espnLeague = "college-football",
            fallbackBroadcastHints = listOf("ESPN", "ABC", "FOX", "CBS", "FS1", "BTN", "SEC Network", "ACC Network", "ESPNU", "ESPN+"),
            isFeaturedDefault = true,
            isCollege = true,
            defaultScoreboardGroup = "80"
        ),

        // Basketball
        LeagueDefinition(
            id = "nba",
            name = "NBA",
            shortName = "NBA",
            category = SportCategory.BASKETBALL,
            espnSport = "basketball",
            espnLeague = "nba",
            fallbackBroadcastHints = listOf("ESPN", "TNT", "ABC", "NBA TV"),
            isFeaturedDefault = true
        ),
        LeagueDefinition(
            id = "ncaam",
            name = "Men's College Basketball",
            shortName = "NCAAM",
            category = SportCategory.BASKETBALL,
            espnSport = "basketball",
            espnLeague = "mens-college-basketball",
            fallbackBroadcastHints = listOf("ESPN", "ESPN2", "CBS", "FOX", "FS1", "BTN", "SEC Network", "ACC Network", "TNT", "TBS", "ESPN+"),
            isFeaturedDefault = true,
            isCollege = true,
            defaultScoreboardGroup = "50"
        ),
        LeagueDefinition(
            id = "ncaaw",
            name = "Women's College Basketball",
            shortName = "NCAAW",
            category = SportCategory.BASKETBALL,
            espnSport = "basketball",
            espnLeague = "womens-college-basketball",
            fallbackBroadcastHints = listOf("ESPN", "ESPN2", "ABC", "FOX", "FS1", "BTN", "SEC Network", "ACC Network", "ESPN+"),
            isFeaturedDefault = true,
            isCollege = true,
            defaultScoreboardGroup = "50"
        ),
        LeagueDefinition(
            id = "wnba",
            name = "WNBA",
            shortName = "WNBA",
            category = SportCategory.BASKETBALL,
            espnSport = "basketball",
            espnLeague = "wnba",
            fallbackBroadcastHints = listOf("ESPN", "ABC", "CBS", "ION", "NBA TV")
        ),

        // Baseball & Softball
        LeagueDefinition(
            id = "mlb",
            name = "MLB",
            shortName = "MLB",
            category = SportCategory.BASEBALL_SOFTBALL,
            espnSport = "baseball",
            espnLeague = "mlb",
            fallbackBroadcastHints = listOf("ESPN", "FOX", "FS1", "TBS", "MLB Network"),
            isFeaturedDefault = true
        ),
        LeagueDefinition(
            id = "college_baseball",
            name = "College Baseball",
            shortName = "NCAA Base",
            category = SportCategory.BASEBALL_SOFTBALL,
            espnSport = "baseball",
            espnLeague = "college-baseball",
            fallbackBroadcastHints = listOf("ESPN", "ESPN2", "ESPNU", "SEC Network", "ACC Network", "BTN", "ESPN+"),
            isCollege = true
        ),
        LeagueDefinition(
            id = "college_softball",
            name = "College Softball",
            shortName = "NCAA Soft",
            category = SportCategory.BASEBALL_SOFTBALL,
            espnSport = "baseball",
            espnLeague = "college-softball",
            fallbackBroadcastHints = listOf("ESPN", "ESPN2", "ESPNU", "SEC Network", "ACC Network", "BTN", "ESPN+"),
            isCollege = true
        ),

        // Soccer - MLS & Major International Leagues
        LeagueDefinition(
            id = "mls",
            name = "MLS",
            shortName = "MLS",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "usa.1",
            fallbackBroadcastHints = listOf("Apple TV", "FOX", "FS1", "MLS"),
            isFeaturedDefault = true
        ),
        LeagueDefinition(
            id = "epl",
            name = "Premier League",
            shortName = "EPL",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "eng.1",
            fallbackBroadcastHints = listOf("NBC", "USA", "Peacock", "Sky Sports", "TNT Sports"),
            isFeaturedDefault = true
        ),
        LeagueDefinition(
            id = "ucl",
            name = "UEFA Champions League",
            shortName = "UCL",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "uefa.champions",
            fallbackBroadcastHints = listOf("CBS", "Paramount+", "CBSSN", "TNT Sports", "TUDN"),
            isFeaturedDefault = true
        ),
        LeagueDefinition(
            id = "laliga",
            name = "La Liga",
            shortName = "LaLiga",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "esp.1",
            fallbackBroadcastHints = listOf("ESPN+", "ESPN", "ESPN Deportes")
        ),
        LeagueDefinition(
            id = "bundesliga",
            name = "Bundesliga",
            shortName = "BL",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "ger.1",
            fallbackBroadcastHints = listOf("ESPN+", "ESPN", "Sky Sports")
        ),
        LeagueDefinition(
            id = "seriea",
            name = "Serie A",
            shortName = "Serie A",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "ita.1",
            fallbackBroadcastHints = listOf("Paramount+", "CBS", "CBSSN", "TNT Sports")
        ),
        LeagueDefinition(
            id = "ligue1",
            name = "Ligue 1",
            shortName = "Ligue 1",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "fra.1",
            fallbackBroadcastHints = listOf("beIN Sports", "beIN")
        ),
        LeagueDefinition(
            id = "uel",
            name = "UEFA Europa League",
            shortName = "UEL",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "uefa.europa",
            fallbackBroadcastHints = listOf("Paramount+", "CBS", "CBSSN", "TNT Sports")
        ),
        LeagueDefinition(
            id = "ligamx",
            name = "Liga MX",
            shortName = "Liga MX",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "mex.1",
            fallbackBroadcastHints = listOf("TUDN", "Univision", "Telemundo", "FS1", "FOX")
        ),
        LeagueDefinition(
            id = "eredivisie",
            name = "Eredivisie",
            shortName = "Ered.",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "ned.1",
            fallbackBroadcastHints = listOf("ESPN+", "ESPN")
        ),
        LeagueDefinition(
            id = "primeira",
            name = "Primeira Liga",
            shortName = "Liga PT",
            category = SportCategory.SOCCER_PRO,
            espnSport = "soccer",
            espnLeague = "por.1",
            fallbackBroadcastHints = listOf("GolTV", "ESPN+")
        ),

        // College Soccer (Men's & Women's)
        LeagueDefinition(
            id = "ncaa_soccer_m",
            name = "Men's College Soccer",
            shortName = "NCAA MSOC",
            category = SportCategory.SOCCER_COLLEGE,
            espnSport = "soccer",
            espnLeague = "usa.ncaa.m.1",
            fallbackBroadcastHints = listOf("ESPN+", "ESPNU", "ACC Network", "BTN", "SEC Network"),
            isCollege = true
        ),
        LeagueDefinition(
            id = "ncaa_soccer_w",
            name = "Women's College Soccer",
            shortName = "NCAA WSOC",
            category = SportCategory.SOCCER_COLLEGE,
            espnSport = "soccer",
            espnLeague = "usa.ncaa.w.1",
            fallbackBroadcastHints = listOf("ESPN+", "ESPNU", "ACC Network", "BTN", "SEC Network"),
            isCollege = true
        ),

        // World Cup & USA National Teams (Men's & Women's)
        LeagueDefinition(
            id = "fifa_world_cup",
            name = "FIFA World Cup (Men's & USA)",
            shortName = "World Cup",
            category = SportCategory.WORLD_CUP_USA,
            espnSport = "soccer",
            espnLeague = "fifa.world",
            fallbackBroadcastHints = listOf("FOX", "FS1", "Telemundo", "Universo", "Peacock")
        ),
        LeagueDefinition(
            id = "fifa_wwc",
            name = "FIFA Women's World Cup (USA)",
            shortName = "WWC",
            category = SportCategory.WORLD_CUP_USA,
            espnSport = "soccer",
            espnLeague = "fifa.wwc",
            fallbackBroadcastHints = listOf("FOX", "FS1", "Telemundo", "Universo", "Peacock")
        ),
        LeagueDefinition(
            id = "usmnt_intl",
            name = "USMNT International & Friendlies",
            shortName = "USMNT",
            category = SportCategory.WORLD_CUP_USA,
            espnSport = "soccer",
            espnLeague = "fifa.friendly",
            fallbackBroadcastHints = listOf("TNT", "TBS", "TruTV", "Max", "Telemundo", "Universo", "Peacock"),
            filterUsaOnly = true
        ),
        LeagueDefinition(
            id = "uswnt_intl",
            name = "USWNT International & Friendlies",
            shortName = "USWNT",
            category = SportCategory.WORLD_CUP_USA,
            espnSport = "soccer",
            espnLeague = "fifa.friendly.w",
            fallbackBroadcastHints = listOf("TNT", "TBS", "TruTV", "Max", "Telemundo", "Universo", "Peacock"),
            filterUsaOnly = true
        ),

        // College Volleyball (Women's & Men's)
        LeagueDefinition(
            id = "ncaa_volleyball_w",
            name = "Women's College Volleyball",
            shortName = "NCAA WVB",
            category = SportCategory.VOLLEYBALL,
            espnSport = "volleyball",
            espnLeague = "womens-college-volleyball",
            fallbackBroadcastHints = listOf("ESPN", "ESPN2", "ESPNU", "BTN", "SEC Network", "ACC Network", "ABC", "ESPN+"),
            isCollege = true
        ),
        LeagueDefinition(
            id = "ncaa_volleyball_m",
            name = "Men's College Volleyball",
            shortName = "NCAA MVB",
            category = SportCategory.VOLLEYBALL,
            espnSport = "volleyball",
            espnLeague = "mens-college-volleyball",
            fallbackBroadcastHints = listOf("ESPN+", "ESPNU", "BTN", "ACC Network", "ESPN2"),
            isCollege = true
        ),

        // Other Sports
        LeagueDefinition(
            id = "nhl",
            name = "NHL",
            shortName = "NHL",
            category = SportCategory.OTHER,
            espnSport = "hockey",
            espnLeague = "nhl",
            fallbackBroadcastHints = listOf("ESPN", "TNT", "ABC", "NHL Network", "ESPN+"),
            isFeaturedDefault = true
        ),
        LeagueDefinition(
            id = "f1",
            name = "Formula 1",
            shortName = "F1",
            category = SportCategory.OTHER,
            espnSport = "racing",
            espnLeague = "f1",
            fallbackBroadcastHints = listOf("ESPN", "ESPN2", "ABC", "Sky Sports")
        ),
        LeagueDefinition(
            id = "nascar",
            name = "NASCAR Cup Series",
            shortName = "NASCAR",
            category = SportCategory.OTHER,
            espnSport = "racing",
            espnLeague = "nascar-premier",
            fallbackBroadcastHints = listOf("FOX", "FS1", "NBC", "USA", "TNT")
        ),
        LeagueDefinition(
            id = "indycar",
            name = "IndyCar Series",
            shortName = "IndyCar",
            category = SportCategory.OTHER,
            espnSport = "racing",
            espnLeague = "irl",
            fallbackBroadcastHints = listOf("FOX", "FS1", "NBC", "Peacock")
        ),
        LeagueDefinition(
            id = "ufc",
            name = "UFC / MMA",
            shortName = "UFC",
            category = SportCategory.OTHER,
            espnSport = "mma",
            espnLeague = "ufc",
            fallbackBroadcastHints = listOf("ESPN", "ESPN+", "ABC", "TNT Sports")
        ),
        LeagueDefinition(
            id = "atp",
            name = "ATP Tennis",
            shortName = "ATP",
            category = SportCategory.OTHER,
            espnSport = "tennis",
            espnLeague = "atp",
            fallbackBroadcastHints = listOf("Tennis Channel", "ESPN", "ESPN2", "ESPN+")
        ),
        LeagueDefinition(
            id = "wta",
            name = "WTA Tennis",
            shortName = "WTA",
            category = SportCategory.OTHER,
            espnSport = "tennis",
            espnLeague = "wta",
            fallbackBroadcastHints = listOf("Tennis Channel", "ESPN", "ESPN2", "ESPN+")
        ),
        LeagueDefinition(
            id = "pga",
            name = "PGA Tour Golf",
            shortName = "PGA",
            category = SportCategory.OTHER,
            espnSport = "golf",
            espnLeague = "pga",
            fallbackBroadcastHints = listOf("CBS", "NBC", "Golf Channel", "ESPN+")
        ),
        LeagueDefinition(
            id = "afl",
            name = "AFL (Australian Football)",
            shortName = "AFL",
            category = SportCategory.OTHER,
            espnSport = "australian-football",
            espnLeague = "afl",
            fallbackBroadcastHints = listOf("FS1", "FS2", "Fox Footy", "TNT Sports")
        ),
        LeagueDefinition(
            id = "rugby_union",
            name = "Rugby Union (Premiership & Six Nations)",
            shortName = "Rugby U",
            category = SportCategory.OTHER,
            espnSport = "rugby",
            espnLeague = "267979",
            fallbackBroadcastHints = listOf("Peacock", "NBC", "TNT Sports", "Sky Sports")
        ),
        LeagueDefinition(
            id = "rugby_league",
            name = "Rugby League (NRL)",
            shortName = "NRL",
            category = SportCategory.OTHER,
            espnSport = "rugby-league",
            espnLeague = "3",
            fallbackBroadcastHints = listOf("FS2", "Fox League", "Sky Sports")
        ),
        LeagueDefinition(
            id = "pll",
            name = "Premier Lacrosse League",
            shortName = "PLL",
            category = SportCategory.OTHER,
            espnSport = "lacrosse",
            espnLeague = "pll",
            fallbackBroadcastHints = listOf("ABC", "ESPN", "ESPN2", "ESPN+")
        )
    )

    val collegeLeagues: List<LeagueDefinition> = listOf(
        "cfb",
        "ncaam",
        "ncaaw",
        "ncaa_soccer_m",
        "ncaa_soccer_w",
        "college_baseball",
        "college_softball",
        "ncaa_volleyball_w",
        "ncaa_volleyball_m"
    ).mapNotNull { id -> leagues.find { it.id == id } }

    /**
     * All 24 IPTV Deck "Sports and leagues" top-level sport entries in exact IPTV Deck order.
     */
    data class IptvDeckSportGroup(
        val id: String,
        val label: String,
        val leagueIds: List<String>
    )

    val sportGroups: List<IptvDeckSportGroup> = listOf(
        IptvDeckSportGroup(
            id = "football",
            label = "Football",
            leagueIds = listOf(
                "epl", "ucl", "laliga", "bundesliga", "seriea", "ligue1", "uel",
                "mls", "ligamx", "eredivisie", "primeira",
                "ncaa_soccer_m", "ncaa_soccer_w",
                "fifa_world_cup", "fifa_wwc", "usmnt_intl", "uswnt_intl"
            )
        ),
        IptvDeckSportGroup(
            id = "basketball",
            label = "Basketball",
            leagueIds = listOf("nba", "ncaam", "ncaaw", "wnba")
        ),
        IptvDeckSportGroup(
            id = "american_football",
            label = "American football",
            leagueIds = listOf("nfl", "cfb")
        ),
        IptvDeckSportGroup(
            id = "baseball",
            label = "Baseball",
            leagueIds = listOf("mlb", "college_baseball", "college_softball")
        ),
        IptvDeckSportGroup(
            id = "tennis",
            label = "Tennis",
            leagueIds = listOf("atp", "wta")
        ),
        IptvDeckSportGroup(
            id = "moto",
            label = "Moto",
            leagueIds = listOf("f1", "nascar", "indycar")
        ),
        IptvDeckSportGroup(
            id = "combat",
            label = "Combat sports",
            leagueIds = listOf("ufc")
        ),
        IptvDeckSportGroup(
            id = "hockey",
            label = "Hockey",
            leagueIds = listOf("nhl")
        ),
        IptvDeckSportGroup(
            id = "cricket",
            label = "Cricket",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "rugby_union",
            label = "Rugby union",
            leagueIds = listOf("rugby_union")
        ),
        IptvDeckSportGroup(
            id = "rugby_league",
            label = "Rugby league",
            leagueIds = listOf("rugby_league")
        ),
        IptvDeckSportGroup(
            id = "golf",
            label = "Golf",
            leagueIds = listOf("pga")
        ),
        IptvDeckSportGroup(
            id = "handball",
            label = "Handball",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "volleyball",
            label = "Volleyball",
            leagueIds = listOf("ncaa_volleyball_w", "ncaa_volleyball_m")
        ),
        IptvDeckSportGroup(
            id = "darts",
            label = "Darts",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "snooker",
            label = "Snooker",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "cycling",
            label = "Cycling",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "australian_football",
            label = "Australian football",
            leagueIds = listOf("afl")
        ),
        IptvDeckSportGroup(
            id = "winter_sports",
            label = "Winter sports",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "skating",
            label = "Skating",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "padel",
            label = "Padel",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "fishing",
            label = "Fishing",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "surfing",
            label = "Surfing",
            leagueIds = emptyList()
        ),
        IptvDeckSportGroup(
            id = "skateboarding",
            label = "Skateboarding",
            leagueIds = emptyList()
        )
    )

    private val leagueToSportGroupId: Map<String, String> = buildMap {
        sportGroups.forEach { group ->
            group.leagueIds.forEach { lid -> put(lid, group.id) }
        }
        put("pll", "american_football")
    }

    private val northAmericanLeagueIds: Set<String> = setOf(
        "nfl", "cfb", "nba", "ncaam", "ncaaw", "wnba",
        "mlb", "college_baseball", "college_softball",
        "nhl", "mls", "ncaa_soccer_m", "ncaa_soccer_w",
        "ncaa_volleyball_w", "ncaa_volleyball_m", "pll"
    )

    fun sportGroupIdForLeague(leagueId: String): String =
        leagueToSportGroupId[leagueId] ?: "football"

    fun isNorthAmericanLeague(leagueId: String): Boolean =
        northAmericanLeagueIds.contains(leagueId)

    fun isLeagueHidden(
        leagueId: String,
        hiddenSports: Set<String>,
        hiddenLeagues: Set<String>
    ): Boolean {
        if (hiddenLeagues.contains(leagueId)) return true
        val sportId = sportGroupIdForLeague(leagueId)
        return hiddenSports.contains(sportId)
    }

    fun leaguesForCategory(category: SportCategory): List<LeagueDefinition> = when (category) {
        SportCategory.ALL -> leagues.filter { it.isFeaturedDefault }
        SportCategory.FOLLOWING -> leagues
        SportCategory.COLLEGE -> collegeLeagues
        else -> leagues.filter { it.category == category }
    }

    fun findById(id: String): LeagueDefinition? = leagues.find { it.id == id }
    fun findBySlug(slug: String): LeagueDefinition? = leagues.find { it.slug == slug }
}
