package com.example.data.repository

import com.example.data.model.ClubMatch
import com.example.data.model.CompetitionType
import com.example.data.model.LeagueStandingRow
import com.example.data.model.MatchStatus

object MarinersSeedData {

    val clubMatches: List<ClubMatch> = listOf(
        ClubMatch(
            id = "isl_next_1",
            competition = CompetitionType.ISL,
            homeTeam = "Mohun Bagan SG",
            awayTeam = "Bengaluru FC",
            dateLabel = "Upcoming • Sat, 7:30 PM IST",
            kickoffOrStatus = "UPCOMING",
            venue = "Vivekananda Yuba Bharati Krirangan, Kolkata",
            status = MatchStatus.UPCOMING,
            highlightNote = "Top-of-the-table clash under Salt Lake lights"
        ),
        ClubMatch(
            id = "afc_next_1",
            competition = CompetitionType.AFC,
            homeTeam = "Mohun Bagan SG",
            awayTeam = "Tractor SC",
            dateLabel = "Upcoming • Wed, 7:30 PM IST",
            kickoffOrStatus = "AFC CL2",
            venue = "Vivekananda Yuba Bharati Krirangan, Kolkata",
            status = MatchStatus.UPCOMING,
            highlightNote = "Continental group stage home test"
        ),
        ClubMatch(
            id = "isl_next_2",
            competition = CompetitionType.ISL,
            homeTeam = "East Bengal FC",
            awayTeam = "Mohun Bagan SG",
            dateLabel = "Upcoming • Sat, 7:30 PM IST",
            kickoffOrStatus = "KOLKATA DERBY",
            venue = "Vivekananda Yuba Bharati Krirangan, Kolkata",
            status = MatchStatus.UPCOMING,
            highlightNote = "The iconic Boro Match — Sabuj Maroon vs Red & Gold"
        ),
        ClubMatch(
            id = "isl_res_1",
            competition = CompetitionType.ISL,
            homeTeam = "Mohun Bagan SG",
            awayTeam = "Kerala Blasters",
            homeScore = 3,
            awayScore = 2,
            dateLabel = "ISL • Full Time",
            kickoffOrStatus = "FT • WIN",
            venue = "Salt Lake Stadium, Kolkata",
            status = MatchStatus.COMPLETED,
            highlightNote = "Late stoppage-time winner sealed all 3 points"
        ),
        ClubMatch(
            id = "isl_res_2",
            competition = CompetitionType.ISL,
            homeTeam = "Odisha FC",
            awayTeam = "Mohun Bagan SG",
            homeScore = 1,
            awayScore = 1,
            dateLabel = "ISL • Full Time",
            kickoffOrStatus = "FT • DRAW",
            venue = "Kalinga Stadium, Bhubaneswar",
            status = MatchStatus.COMPLETED,
            highlightNote = "Resilient away point on the road"
        ),
        ClubMatch(
            id = "durand_res_1",
            competition = CompetitionType.DURAND,
            homeTeam = "Mohun Bagan SG",
            awayTeam = "NorthEast United",
            homeScore = 2,
            awayScore = 2,
            dateLabel = "Durand Cup • Final",
            kickoffOrStatus = "FT (3-4 PENS)",
            venue = "Salt Lake Stadium, Kolkata",
            status = MatchStatus.COMPLETED,
            highlightNote = "Thrilling 133rd Durand Cup final"
        ),
        ClubMatch(
            id = "durand_res_2",
            competition = CompetitionType.DURAND,
            homeTeam = "Mohun Bagan SG",
            awayTeam = "Bengaluru FC",
            homeScore = 2,
            awayScore = 2,
            dateLabel = "Durand Cup • Semi-Final",
            kickoffOrStatus = "FT (4-3 PENS)",
            venue = "Salt Lake Stadium, Kolkata",
            status = MatchStatus.COMPLETED,
            highlightNote = "Vishal Kaith heroics in the penalty shootout"
        ),
        ClubMatch(
            id = "afc_res_1",
            competition = CompetitionType.AFC,
            homeTeam = "Ravshan Kulob",
            awayTeam = "Mohun Bagan SG",
            homeScore = 0,
            awayScore = 0,
            dateLabel = "AFC Champions League Two",
            kickoffOrStatus = "FT • DRAW",
            venue = "Central Republican Stadium",
            status = MatchStatus.COMPLETED,
            highlightNote = "Clean sheet on continental travel"
        )
    )

    val islStandings: List<LeagueStandingRow> = listOf(
        LeagueStandingRow(1, "Mohun Bagan Super Giant", "MBSG", 18, 13, 3, 2, 22, 42, listOf("W", "W", "D", "W", "W"), mbsgClub = true),
        LeagueStandingRow(2, "FC Goa", "FCG", 18, 10, 5, 3, 13, 35, listOf("W", "D", "W", "W", "L")),
        LeagueStandingRow(3, "Jamshedpur FC", "JFC", 18, 11, 1, 6, 4, 34, listOf("W", "L", "W", "W", "W")),
        LeagueStandingRow(4, "Bengaluru FC", "BFC", 18, 9, 4, 5, 8, 31, listOf("L", "W", "D", "W", "L")),
        LeagueStandingRow(5, "NorthEast United FC", "NEU", 18, 8, 5, 5, 11, 29, listOf("D", "W", "D", "L", "W")),
        LeagueStandingRow(6, "Mumbai City FC", "MCFC", 18, 8, 5, 5, 4, 29, listOf("W", "D", "L", "W", "D")),
        LeagueStandingRow(7, "Odisha FC", "OFC", 18, 6, 7, 5, 5, 25, listOf("D", "D", "W", "L", "D")),
        LeagueStandingRow(8, "Kerala Blasters FC", "KBFC", 18, 6, 4, 8, -2, 22, listOf("L", "W", "L", "D", "W")),
        LeagueStandingRow(9, "Punjab FC", "PFC", 18, 7, 1, 10, -4, 22, listOf("L", "L", "W", "L", "W")),
        LeagueStandingRow(10, "Chennaiyin FC", "CFC", 18, 5, 5, 8, -5, 20, listOf("D", "L", "W", "L", "D")),
        LeagueStandingRow(11, "East Bengal FC", "EBFC", 18, 5, 3, 10, -7, 18, listOf("L", "L", "W", "D", "L")),
        LeagueStandingRow(12, "Hyderabad FC", "HFC", 18, 3, 5, 10, -16, 14, listOf("L", "D", "L", "W", "L")),
        LeagueStandingRow(13, "Mohammedan SC", "MSC", 18, 2, 5, 11, -18, 11, listOf("D", "L", "L", "L", "D"))
    )
}
