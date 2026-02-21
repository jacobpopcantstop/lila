package lila.openingTrainer

import chess.format.Uci
import chess.format.pgn.SanStr
import chess.IntRating
import com.softwaremill.tagging.*
import play.api.libs.json.{ JsValue, Json, Reads }
import play.api.libs.ws.JsonBodyReadables.*
import play.api.libs.ws.StandaloneWSClient

final class TrainerExplorer(
    ws: StandaloneWSClient,
    explorerEndpoint: String @@ ExplorerEndpoint
)(using Executor):

  private val requestTimeout = 4.seconds

  def allMoves(play: Vector[Uci], config: TrainerConfig): Fu[Option[ExplorerResponse]] =
    ws.url(s"$explorerEndpoint/lichess")
      .withQueryStringParameters(
        "play"        -> play.map(_.uci).mkString(","),
        "ratings"     -> config.ratings.mkString(","),
        "speeds"      -> config.speeds.map(_.key).mkString(","),
        "topGames"    -> "0",
        "recentGames" -> "0",
        "source"      -> "openingTrainer"
      )
      .withRequestTimeout(requestTimeout)
      .get()
      .flatMap:
        case res if res.status == 404 => fuccess(none)
        case res if res.status != 200 =>
          fufail(s"Opening trainer explorer error: ${res.status}")
        case res =>
          val json = res.body[JsValue]
          json
            .validate[ExplorerPosition]
            .fold(
              err => fufail(s"Opening trainer parse error: $err"),
              pos =>
                if pos.moves.isEmpty then fuccess(none)
                else
                  val totalGames = pos.totalGames
                  val ranked = pos.moves.sortBy(-_.sum).zipWithIndex.map: (m, i) =>
                    val whiteWinRate =
                      if m.sum > 0 then m.white.toDouble / m.sum
                      else 0.5
                    RankedMove(
                      uci = Uci(m.uci).get,
                      san = m.san,
                      rank = i + 1,
                      games = m.sum,
                      totalGames = totalGames,
                      percent = if totalGames > 0 then m.sum * 100d / totalGames else 0,
                      whiteWinRate = whiteWinRate,
                      averageRating = m.averageRating.value
                    )
                  fuccess(ExplorerResponse(ranked.head, ranked, totalGames).some)
            )

private case class ExplorerMove(
    uci: String,
    san: SanStr,
    averageRating: IntRating,
    white: Long,
    draws: Long,
    black: Long
):
  def sum = white + draws + black

private case class ExplorerPosition(
    white: Long,
    draws: Long,
    black: Long,
    moves: List[ExplorerMove]
):
  def totalGames = white + draws + black

private object ExplorerPosition:
  import lila.common.Json.given
  given Reads[ExplorerMove]    = Json.reads
  given Reads[ExplorerPosition] = Json.reads
