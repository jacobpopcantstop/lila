package controllers

import chess.format.Uci
import chess.{ Color, Speed }
import play.api.libs.json.Json
import play.api.mvc.*

import lila.app.{ *, given }
import lila.openingTrainer.{ JsonView, TrainerConfig }

final class OpeningTrainer(env: Env) extends LilaController(env):

  def index = Open:
    Ok.page(views.openingTrainer.index)

  def start = OpenBody:
    given play.api.mvc.Request[?] = ctx.body
    bindForm(trainerConfigForm)(
      _ => BadRequest("Invalid config"),
      config =>
        env.openingTrainer.api.start(config).map:
          case Some(session) => JsonOk(JsonView.writeSession(session))
          case None          => BadRequest(Json.obj("error" -> "Could not start drill"))
    )

  def move(sessionId: String) = OpenBody:
    given play.api.mvc.Request[?] = ctx.body
    bindForm(moveForm)(
      _ => BadRequest("Invalid move"),
      uciStr =>
        Uci(uciStr) match
          case None => fuccess(BadRequest(Json.obj("error" -> "Invalid UCI")))
          case Some(uci) =>
            env.openingTrainer.api.playMoveAndGetBotResponse(sessionId, uci).map:
              case Some(resp) => JsonOk(JsonView.writeMoveResponse(resp))
              case None       => NotFound(Json.obj("error" -> "Session not found or invalid move"))
    )

  def result(sessionId: String) = Open:
    env.openingTrainer.api.finish(sessionId) match
      case Some(result) => JsonOk(JsonView.writeResult(result))
      case None         => NotFound(Json.obj("error" -> "Session not found"))

  private val moveForm = play.api.data.Form(
    play.api.data.Forms.single("uci" -> play.api.data.Forms.nonEmptyText)
  )

  private val trainerConfigForm =
    import play.api.data.*
    import play.api.data.Forms.*
    Form(
      mapping(
        "opening"     -> optional(text),
        "fen"         -> optional(text),
        "playerColor" -> text,
        "moveDepth"   -> number(min = 5, max = 20),
        "ratings"     -> text,
        "speeds"      -> text
      ): (openingKey, fen, colorStr, moveDepth, ratingsStr, speedsStr) =>
        TrainerConfig(
          opening = openingKey.flatMap(chess.opening.OpeningDb.findByKey),
          fen = fen.flatMap(f => chess.format.Fen.readStandard(chess.format.Fen.Full(f))),
          playerColor = Color.fromName(colorStr).getOrElse(Color.White),
          moveDepth = moveDepth,
          ratings = ratingsStr.split(",").flatMap(_.trim.toIntOption).toSet,
          speeds = speedsStr.split(",").flatMap(s => Speed(s.trim)).toSet
        )
      (_ => None)
    )
