package lila.openingTrainer

import chess.format.{ Fen, StandardFen, Uci }
import chess.format.pgn.SanStr
import chess.opening.Opening
import chess.{ Color, Speed }

case class TrainerConfig(
    opening: Option[Opening],
    fen: Option[StandardFen],
    playerColor: Color,
    moveDepth: Int,
    ratings: Set[Int],
    speeds: Set[Speed]
):
  def effectiveStartFen: StandardFen =
    fen.getOrElse(opening.fold(StandardFen.initial)(_.fen))

enum MoveClass:
  case Book, Good, Inaccuracy, Mistake, Blunder, Novel

case class RankedMove(
    uci: Uci,
    san: SanStr,
    rank: Int,
    games: Long,
    totalGames: Long,
    percent: Double,
    whiteWinRate: Double,
    averageRating: Int
)

case class ExplorerResponse(
    bestMove: RankedMove,
    allMoves: List[RankedMove],
    totalGames: Long
)

case class TrainerMove(
    ply: Int,
    playerMove: Uci,
    playerMoveSan: SanStr,
    bookMove: Uci,
    bookMoveSan: SanStr,
    bookMovePopularity: Double,
    cpLoss: Option[Int],
    accuracyPercent: Option[Double],
    isBookMove: Boolean,
    bookRank: Option[Int],
    classification: MoveClass
)

case class Weakness(
    description: String,
    ply: Int,
    severity: MoveClass,
    suggestion: String
)

case class TrainerResult(
    moves: List[TrainerMove],
    totalCpLoss: Int,
    averageCpLoss: Double,
    accuracyPercent: Double,
    bookMoveRate: Double,
    topThreeRate: Double,
    weaknesses: List[Weakness],
    score: Int
)

case class BotMoveResponse(
    uci: Uci,
    san: SanStr,
    popularity: Double,
    games: Long
)

case class TrainerSession(
    id: String,
    config: TrainerConfig,
    moves: Vector[TrainerMove],
    currentFen: StandardFen,
    playHistory: Vector[Uci],
    currentPly: Int,
    isComplete: Boolean
)

case class TrainerMoveResponse(
    evaluation: TrainerMove,
    botMove: Option[BotMoveResponse],
    currentFen: StandardFen,
    isComplete: Boolean
)
