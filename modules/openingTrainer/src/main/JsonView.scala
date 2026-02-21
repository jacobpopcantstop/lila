package lila.openingTrainer

import play.api.libs.json.*

object JsonView:

  def writeSession(s: TrainerSession): JsObject = Json.obj(
    "id"         -> s.id,
    "currentFen" -> s.currentFen.value,
    "currentPly" -> s.currentPly,
    "isComplete" -> s.isComplete,
    "moveDepth"  -> s.config.moveDepth,
    "playerColor" -> s.config.playerColor.name,
    "moves"      -> s.moves.map(writeTrainerMove)
  )

  def writeTrainerMove(m: TrainerMove): JsObject =
    Json
      .obj(
        "ply"                -> m.ply,
        "playerMove"         -> m.playerMove.uci,
        "playerMoveSan"      -> m.playerMoveSan.value,
        "bookMove"           -> m.bookMove.uci,
        "bookMoveSan"        -> m.bookMoveSan.value,
        "bookMovePopularity" -> m.bookMovePopularity,
        "isBookMove"         -> m.isBookMove,
        "classification"     -> m.classification.toString.toLowerCase
      )
      .add("cpLoss", m.cpLoss)
      .add("accuracyPercent", m.accuracyPercent)
      .add("bookRank", m.bookRank)

  def writeMoveResponse(r: TrainerMoveResponse): JsObject =
    Json
      .obj(
        "evaluation" -> writeTrainerMove(r.evaluation),
        "currentFen" -> r.currentFen.value,
        "isComplete" -> r.isComplete
      )
      .add("botMove", r.botMove.map(writeBotMove))

  def writeBotMove(b: BotMoveResponse): JsObject = Json.obj(
    "uci"        -> b.uci.uci,
    "san"        -> b.san.value,
    "popularity" -> b.popularity,
    "games"      -> b.games
  )

  def writeResult(r: TrainerResult): JsObject = Json.obj(
    "moves"          -> r.moves.map(writeTrainerMove),
    "totalCpLoss"    -> r.totalCpLoss,
    "averageCpLoss"  -> r.averageCpLoss,
    "accuracyPercent" -> r.accuracyPercent,
    "bookMoveRate"   -> r.bookMoveRate,
    "topThreeRate"   -> r.topThreeRate,
    "weaknesses"     -> r.weaknesses.map(writeWeakness),
    "score"          -> r.score
  )

  def writeWeakness(w: Weakness): JsObject = Json.obj(
    "description" -> w.description,
    "ply"         -> w.ply,
    "severity"    -> w.severity.toString.toLowerCase,
    "suggestion"  -> w.suggestion
  )
