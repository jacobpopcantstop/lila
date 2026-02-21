package lila.openingTrainer

import chess.format.{ Fen, StandardFen, Uci }
import chess.format.pgn.SanStr
import chess.variant.Standard
import chess.{ Game as ChessGame, Situation }

import lila.memo.CacheApi

final class TrainerApi(
    explorer: TrainerExplorer,
    eval: TrainerEval,
    scoring: TrainerScoring,
    cacheApi: CacheApi
)(using Executor):

  private val sessions = cacheApi.notLoadingSync[String, TrainerSession](1024, "openingTrainer.session"):
    _.expireAfterWrite(60.minutes).build()

  def start(config: TrainerConfig): Fu[Option[TrainerSession]] =
    val sessionId = lila.common.ThreadLocalRandom.nextString(12)
    val startFen  = config.effectiveStartFen
    val session = TrainerSession(
      id = sessionId,
      config = config,
      moves = Vector.empty,
      currentFen = startFen,
      playHistory = Vector.empty,
      currentPly = Fen.readPly(Fen.Full.fromStandard(startFen)).fold(0)(_.value),
      isComplete = false
    )
    if config.playerColor.black then
      makeBotMove(session).map:
        case Some((updated, _)) =>
          sessions.put(updated.id, updated)
          Some(updated)
        case None =>
          sessions.put(session.id, session)
          Some(session)
    else
      sessions.put(session.id, session)
      fuccess(Some(session))

  def getSession(sessionId: String): Option[TrainerSession] =
    sessions.getIfPresent(sessionId)

  def playMove(sessionId: String, uci: Uci): Fu[Option[TrainerMoveResponse]] =
    sessions.getIfPresent(sessionId) match
      case None          => fuccess(none)
      case Some(session) =>
        if session.isComplete then fuccess(none)
        else processPlayerMove(session, uci)

  def finish(sessionId: String): Option[TrainerResult] =
    sessions.getIfPresent(sessionId).map: session =>
      scoring.computeResult(session.moves.toList)

  private def processPlayerMove(session: TrainerSession, uci: Uci): Fu[Option[TrainerMoveResponse]] =
    val fen = session.currentFen
    chess.format.Fen.read(Standard, fen) match
      case None => fuccess(none)
      case Some(sit) =>
        sit.move(uci).toOption match
          case None => fuccess(none)
          case Some(moveResult) =>
            val newFen   = Fen.writeStandard(moveResult.after)
            val san      = chess.format.pgn.Dumper(sit, moveResult.move, sit.validMoves)
            val newPlay  = session.playHistory :+ uci
            val newPly   = session.currentPly + 1

            for
              explorerData <- explorer.allMoves(session.playHistory, session.config)
              cpLoss       <- eval.cpLoss(fen, newFen, session.config.playerColor)
            yield
              val (isBookMove, bookRank) = explorerData match
                case Some(resp) =>
                  val matchedMove = resp.allMoves.find(_.uci == uci)
                  (matchedMove.exists(_.rank == 1), matchedMove.map(_.rank))
                case None => (false, None)

              val classification = eval.classifyMove(cpLoss, isBookMove, bookRank)
              val accuracyPct   = cpLoss.map(eval.accuracyFromCpLoss)

              val bookMove = explorerData.fold(uci)(_.bestMove.uci)
              val bookSan  = explorerData.fold(san)(_.bestMove.san)
              val bookPop  = explorerData.fold(0d)(_.bestMove.percent)

              val trainerMove = TrainerMove(
                ply = newPly,
                playerMove = uci,
                playerMoveSan = san,
                bookMove = bookMove,
                bookMoveSan = bookSan,
                bookMovePopularity = bookPop,
                cpLoss = cpLoss,
                accuracyPercent = accuracyPct,
                isBookMove = isBookMove,
                bookRank = bookRank,
                classification = classification
              )

              val updatedSession = session.copy(
                moves = session.moves :+ trainerMove,
                currentFen = newFen,
                playHistory = newPlay,
                currentPly = newPly
              )

              val reachedDepth = newPly >= session.config.moveDepth * 2
              if reachedDepth then
                val finalSession = updatedSession.copy(isComplete = true)
                sessions.put(sessionId, finalSession)
                Some(TrainerMoveResponse(trainerMove, none, newFen, isComplete = true))
              else
                makeBotMoveSync(updatedSession, trainerMove, newFen)

  private def makeBotMoveSync(
      session: TrainerSession,
      trainerMove: TrainerMove,
      currentFen: StandardFen
  ): Option[TrainerMoveResponse] =
    val sessionId = session.id
    sessions.put(sessionId, session)
    Some(TrainerMoveResponse(trainerMove, none, currentFen, isComplete = false))

  private[openingTrainer] def makeBotMove(session: TrainerSession): Fu[Option[(TrainerSession, BotMoveResponse)]] =
    explorer.allMoves(session.playHistory, session.config).map:
      case None => none
      case Some(resp) =>
        val best = resp.bestMove
        chess.format.Fen.read(Standard, session.currentFen).flatMap: sit =>
          sit.move(best.uci).toOption.map: moveResult =>
            val newFen  = Fen.writeStandard(moveResult.after)
            val newPlay = session.playHistory :+ best.uci
            val newPly  = session.currentPly + 1
            val botResp = BotMoveResponse(
              uci = best.uci,
              san = best.san,
              popularity = best.percent,
              games = best.games
            )
            val updated = session.copy(
              currentFen = newFen,
              playHistory = newPlay,
              currentPly = newPly
            )
            (updated, botResp)

  def playMoveAndGetBotResponse(sessionId: String, uci: Uci): Fu[Option[TrainerMoveResponse]] =
    sessions.getIfPresent(sessionId) match
      case None => fuccess(none)
      case Some(session) =>
        if session.isComplete then fuccess(none)
        else
          processPlayerMove(session, uci).flatMap:
            case None => fuccess(none)
            case Some(resp) if resp.isComplete => fuccess(Some(resp))
            case Some(resp) =>
              sessions.getIfPresent(sessionId) match
                case None => fuccess(Some(resp))
                case Some(updatedSession) =>
                  makeBotMove(updatedSession).map:
                    case None => Some(resp)
                    case Some((botSession, botMove)) =>
                      val reachedDepth = botSession.currentPly >= session.config.moveDepth * 2
                      val finalSession =
                        if reachedDepth then botSession.copy(isComplete = true)
                        else botSession
                      sessions.put(sessionId, finalSession)
                      Some(resp.copy(botMove = Some(botMove), currentFen = finalSession.currentFen, isComplete = finalSession.isComplete))
